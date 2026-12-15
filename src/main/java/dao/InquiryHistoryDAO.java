package dao;

import model.Admin;
import model.InquiryHistoryPage;
import java.util.ArrayList;
import java.util.List;
import java.sql.*;
import java.util.Collections;
import java.util.Set;
import java.util.StringJoiner;

/** 신청을 지우지 않고 삭제 시점의 행을 inquiries_his에 한 번만 기록한다. */
public class InquiryHistoryDAO {
    private final Connection conn;
    private Boolean installed;

    public InquiryHistoryDAO(Connection conn) {
        this.conn = conn;
    }

    // 마이그레이션 전에는 기존 게시판은 계속 제공하고 이력 쓰기만 비활성화한다.
    public boolean isInstalled() throws SQLException {
        if (installed == null) {
            if (LocalInquiryArchive.enabled()) {
                installed = LocalInquiryArchive.installed();
                return installed;
            }
            try (Statement st = conn.createStatement();
                 ResultSet ignored = st.executeQuery("SELECT id, deleted_at, deleted_by FROM inquiries_his LIMIT 0")) {
                installed = true;
            } catch (SQLException e) {
                if (e.getErrorCode() != 1146 || !"42S02".equals(e.getSQLState())) throw e;
                installed = false;
            }
        }
        return installed;
    }

    /** 목록과 전체 건수 모두 요청 파라미터가 아닌 로그인 계정의 업체를 기준으로 제한한다. */
    public InquiryHistoryPage getHistoryPage(Admin viewer, int requestedPage, int pageSize) throws SQLException {
        if (viewer == null || !viewer.canArchiveInquiries()) throw new SecurityException("삭제 이력 조회 권한이 없습니다.");
        if (LocalInquiryArchive.enabled()) {
            try (Connection local = LocalInquiryArchive.open()) {
                return readHistoryPage(local, viewer, requestedPage, pageSize);
            }
        }
        return readHistoryPage(conn, viewer, requestedPage, pageSize);
    }

    private InquiryHistoryPage readHistoryPage(Connection history, Admin viewer, int requestedPage, int pageSize) throws SQLException {
        boolean ownCompanyOnly = !"MASTER".equals(viewer.getRole());
        String from = " FROM inquiries_his" + (ownCompanyOnly ? " WHERE company_id = ?" : "");
        long totalCount;
        try (PreparedStatement ps = history.prepareStatement("SELECT COUNT(*)" + from)) {
            if (ownCompanyOnly) ps.setString(1, viewer.getCompanyId());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                totalCount = rs.getLong(1);
            }
        }
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        int page = Math.max(1, Math.min(requestedPage, totalPages));
        if (totalCount == 0) return new InquiryHistoryPage(0, page, 0, List.of());

        String sql = "SELECT id, company_id, title, name, created_at, deleted_by, deleted_at" + from
            + " ORDER BY deleted_at DESC, id DESC LIMIT ? OFFSET ?";
        List<InquiryHistoryPage.Entry> entries = new ArrayList<>();
        try (PreparedStatement ps = history.prepareStatement(sql)) {
            int idx = 1;
            if (ownCompanyOnly) ps.setString(idx++, viewer.getCompanyId());
            ps.setInt(idx++, pageSize);
            ps.setLong(idx, (long) (page - 1) * pageSize);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new InquiryHistoryPage.Entry(rs.getLong("id"), rs.getString("company_id"),
                        rs.getString("title"), rs.getString("name"), rs.getTimestamp("created_at"),
                        rs.getString("deleted_by"), rs.getTimestamp("deleted_at")));
                }
            }
        }
        return new InquiryHistoryPage(totalCount, page, totalPages, entries);
    }

    // 원본 테이블의 별칭은 i로 통일한다. 목록, 건수, 상세가 같은 조건을 쓴다.
    String visibleInquiry() throws SQLException {
        if (LocalInquiryArchive.enabled()) return LocalInquiryArchive.visibleOnSource();
        return isInstalled() ? "NOT EXISTS (SELECT 1 FROM inquiries_his h WHERE h.id = i.id)" : "1=1";
    }

    // 화면 모델에 없는 유입·진단 컬럼도 포함한다. 테이블 컬럼 순서가 달라도 이름으로 매핑한다.
    private String snapshotColumns() throws SQLException {
        StringJoiner columns = new StringJoiner(", ");
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM inquiries LIMIT 0")) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                columns.add("`" + meta.getColumnName(i).replace("`", "``") + "`");
            }
        }
        return columns.toString();
    }

    /** 전용 요청 커넥션에서 실행한다. 처리할 수 없는 ID가 하나라도 있으면 전체를 취소한다. */
    public boolean archive(Set<Long> ids, Admin actor) throws SQLException {
        if (actor == null || !actor.canArchiveInquiries() || ids.isEmpty()) return false;
        if (LocalInquiryArchive.enabled()) return LocalInquiryArchive.archive(conn, ids, actor);
        boolean master = "MASTER".equals(actor.getRole());
        String columns = snapshotColumns();
        String sql = "INSERT INTO inquiries_his (" + columns + ", deleted_by, deleted_at) "
            + "SELECT " + columns + ", ?, CURRENT_TIMESTAMP FROM inquiries i WHERE i.id IN ("
            + String.join(",", Collections.nCopies(ids.size(), "?")) + ")"
            + (master ? "" : " AND i.company_id = ?") + " ORDER BY i.id";

        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int index = 1;
            ps.setString(index++, actor.getEmail());
            for (long id : ids) ps.setLong(index++, id);
            if (!master) ps.setString(index, actor.getCompanyId());
            if (ps.executeUpdate() != ids.size()) {
                conn.rollback();
                return false;
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            conn.rollback();
            if (e.getErrorCode() == 1062) return false; // 다른 탭/관리자가 먼저 처리함
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
}
