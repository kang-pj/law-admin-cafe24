package dao;

import model.Admin;
import model.AnomalyTab;
import model.IpListPage;
import model.IpListPage.Source;
import model.IpListPage.Status;
import util.JsonFieldReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class IpListDAO {
    private static final String BY_TYPE = " FROM blacklist WHERE list_type = ?";
    private static final String OWNED_LIST = BY_TYPE + " AND company_id = ?";
    private static final String OWNED_POLICIES = " FROM company_blocked_ips WHERE company_id = ?";
    private static final String COUNT = "SELECT COUNT(*)";
    private static final String LIST_ROWS = "SELECT id, ip_address, request_data, detected_pattern, reason,"
        + " blocked_by, memo, is_blocked, NULL AS is_active, detected_at AS recorded_at, 0 AS is_policy";
    private static final String POLICY_ROWS = "SELECT id, ip_address AS policy_ip, reason AS policy_reason, NULL AS is_blocked, is_active,"
        + " created_at AS recorded_at, 1 AS is_policy";
    private static final String COMPANY_COUNT = "SELECT (" + COUNT + OWNED_LIST + ") + (" + COUNT + OWNED_POLICIES + ")";
    // 두 테이블의 문자 정렬 규칙이 다르다. 페이지 키만 합치고, 텍스트는 원본 컬럼에서 읽는다.
    private static final String COMPANY_ROWS = "SELECT k.id AS id, k.recorded_at AS recorded_at, k.is_policy AS is_policy,"
        + " b.ip_address, b.request_data, b.detected_pattern, b.reason, b.blocked_by, b.memo, b.is_blocked,"
        + " p.ip_address AS policy_ip, p.reason AS policy_reason, p.is_active"
        + " FROM (SELECT id, detected_at AS recorded_at, 0 AS is_policy" + OWNED_LIST
        + " UNION ALL SELECT id, created_at, 1" + OWNED_POLICIES + ") k"
        + " LEFT JOIN blacklist b ON k.is_policy = 0 AND b.id = k.id"
        + " LEFT JOIN company_blocked_ips p ON k.is_policy = 1 AND p.id = k.id";
    // 같은 시각, 같은 번호가 두 테이블에 모두 있을 수 있다.
    private static final String PAGE_ORDER = " ORDER BY recorded_at DESC, id DESC, is_policy ASC LIMIT ? OFFSET ?";
    private final Connection conn;

    public IpListDAO(Connection conn) { this.conn = conn; }

    public IpListPage getPage(Admin viewer, AnomalyTab tab, int requestedPage, int pageSize) throws SQLException {
        if (tab == null || !tab.canReadIpList(viewer)) throw new SecurityException("IP 목록 조회 권한이 없습니다.");
        if ("MASTER".equals(viewer.getRole())) {
            return readPage(COUNT + BY_TYPE, LIST_ROWS + BY_TYPE, List.of(tab.listType()), requestedPage, pageSize, false);
        }
        String companyId = viewer.getCompanyId();
        if (!hasBlacklistCompanyId()) {
            return readPage(COUNT + OWNED_POLICIES, POLICY_ROWS + OWNED_POLICIES, List.of(companyId),
                requestedPage, pageSize, true);
        }
        return readPage(COMPANY_COUNT, COMPANY_ROWS, List.of(tab.listType(), companyId, companyId),
            requestedPage, pageSize, false);
    }

    private boolean hasBlacklistCompanyId() throws SQLException {
        // 이 조회에는 컬럼이 하나뿐이다. 다른 조회의 컬럼 오류를 마이그레이션 전 상태로 취급하지 않는다.
        try (PreparedStatement ps = conn.prepareStatement("SELECT company_id FROM blacklist WHERE 1 = 0");
             ResultSet ignored = ps.executeQuery()) {
            return true;
        } catch (SQLException e) {
            if ("42S22".equals(e.getSQLState())) return false;
            throw e;
        }
    }

    private IpListPage readPage(String countSql, String rowsSql, List<String> filters, int requestedPage, int pageSize,
                                boolean companyBlacklistPending) throws SQLException {
        long count;
        try (PreparedStatement ps = conn.prepareStatement(countSql)) {
            bindFilters(ps, filters);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                count = rs.getLong(1);
            }
        }
        int pages = (int) Math.ceil((double) count / pageSize);
        int page = Math.max(1, Math.min(requestedPage, pages));
        if (count == 0) return new IpListPage(0, page, 0, List.of(), companyBlacklistPending);

        List<IpListPage.Entry> entries = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(rowsSql + PAGE_ORDER)) {
            int next = bindFilters(ps, filters);
            ps.setInt(next, pageSize);
            ps.setLong(next + 1, (long) (page - 1) * pageSize);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Source source = rs.getBoolean("is_policy") ? Source.COMPANY_POLICY : Source.IP_LIST;
                    boolean policy = source == Source.COMPANY_POLICY;
                    String reason = rs.getString(policy ? "policy_reason" : "reason");
                    String anomaly = policy ? "수동 차단 정책" : anomalyLabel(rs.getString("detected_pattern"));
                    String handledBy = policy ? null : rs.getString("blocked_by");
                    String memo = policy ? null : rs.getString("memo");
                    String registeredName = policy ? null : registeredName(rs.getString("request_data"));
                    entries.add(new IpListPage.Entry(rs.getLong("id"), rs.getString(policy ? "policy_ip" : "ip_address"),
                        registeredName, anomaly, reason, handledBy, memo, source, readStatus(rs, source),
                        rs.getTimestamp("recorded_at")));
                }
            }
        }
        return new IpListPage(count, page, pages, entries, companyBlacklistPending);
    }

    private static int bindFilters(PreparedStatement ps, List<String> filters) throws SQLException {
        int next = 1;
        for (String value : filters) ps.setString(next++, value);
        return next;
    }

    private static Status readStatus(ResultSet rs, Source source) throws SQLException {
        if (source == Source.IP_LIST) {
            boolean blocked = rs.getBoolean("is_blocked");
            if (rs.wasNull()) return Status.UNKNOWN;
            return blocked ? Status.BLOCKED : Status.UNBLOCKED;
        }
        String active = rs.getString("is_active");
        if ("Y".equals(active)) return Status.ACTIVE;
        if ("N".equals(active)) return Status.INACTIVE;
        return Status.UNKNOWN;
    }

    private static String registeredName(String requestData) {
        String name = JsonFieldReader.topLevelString(requestData, "name");
        if (name == null || name.isBlank()) return null;
        return name.trim();
    }

    private static String anomalyLabel(String code) {
        if (code == null || code.isBlank()) return null;
        return switch (code) {
            case "SQL_INJECTION" -> "SQL 인젝션";
            case "XSS_ATTACK" -> "XSS 공격";
            case "FAKE_NAME" -> "비정상 이름";
            case "FAKE_USER_AGENT" -> "User-Agent 위조";
            case "EXCESSIVE_REQUESTS" -> "과도한 요청";
            case "REPEATED_PHONE" -> "전화번호 반복";
            case "ABNORMAL_DEBT" -> "비정상 채무 정보";
            case "CAPTCHA_FAILED" -> "캡차 실패";
            default -> code;
        };
    }
}
