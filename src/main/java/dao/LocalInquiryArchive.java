package dao;

import model.Admin;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Set;
import java.util.StringJoiner;

/** 8099 전용. 기본 DB는 읽기만 하고 명시적으로 선택된 신청만 로컬 파일 DB에 보관한다. */
public final class LocalInquiryArchive {
    private static final String FILE = System.getenv("LAW_PREVIEW_ARCHIVE_FILE");
    private static final String TABLE = "inquiries_his";

    private LocalInquiryArchive() {}
    public static boolean enabled() { return FILE != null && !FILE.isBlank(); }

    static Connection open() throws SQLException {
        if (!enabled() || !Path.of(FILE).isAbsolute() || FILE.contains(";")) {
            throw new SQLException("유효한 로컬 이력 경로가 필요합니다.");
        }
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("local-preview 프로필이 필요합니다.", e);
        }
        String password = System.getenv("LAW_PREVIEW_ARCHIVE_PASSWORD");
        if (password == null || password.isBlank()) throw new SQLException("로컬 이력 비밀번호가 없습니다.");
        // 열린 파일만 사용한다. 시작할 때 저장소가 사라져도 빈 이력으로 조용히 대체하지 않는다.
        return DriverManager.getConnection("jdbc:h2:file:" + FILE + ";IFEXISTS=TRUE;CIPHER=AES;TRACE_LEVEL_FILE=0",
            "sa", password + " " + password);
    }

    static boolean installed() throws SQLException {
        try (Connection local = open(); Statement st = local.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, deleted_by, deleted_at FROM " + TABLE + " WHERE 1=0")) {
            return true;
        }
    }

    /** 원격 SQL에 로컬의 양수 BIGINT 키만 넣는다. 입력 문자열/신청 내용은 포함하지 않는다. */
    static String visibleOnSource() throws SQLException {
        StringJoiner ids = new StringJoiner(",");
        try (Connection local = open(); Statement st = local.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM " + TABLE)) {
            while (rs.next()) ids.add(Long.toString(rs.getLong(1)));
        }
        return ids.length() == 0 ? "1=1" : "i.id NOT IN (" + ids + ")";
    }

    static boolean archive(Connection source, Set<Long> ids, Admin actor) throws SQLException {
        if (actor == null || !actor.canArchiveInquiries() || ids.isEmpty()) return false;
        boolean master = "MASTER".equals(actor.getRole());
        String sql = "SELECT i.* FROM inquiries i WHERE i.id IN (" + String.join(",", Collections.nCopies(ids.size(), "?"))
            + ")" + (master ? "" : " AND i.company_id = ?") + " ORDER BY i.id";
        try (PreparedStatement read = source.prepareStatement(sql); Connection local = open()) {
            int idx = 1;
            for (long id : ids) read.setLong(idx++, id);
            if (!master) read.setString(idx, actor.getCompanyId());
            local.setAutoCommit(false);
            try (ResultSet rs = read.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                StringJoiner columns = new StringJoiner(",");
                for (int n = 1; n <= meta.getColumnCount(); n++) {
                    String name = meta.getColumnName(n);
                    if (!name.matches("[a-z][a-z0-9_]*")) throw new SQLException("지원하지 않는 신청 컬럼입니다.");
                    columns.add(name);
                }
                String insert = "INSERT INTO " + TABLE + " (" + columns + ",deleted_by,deleted_at) VALUES ("
                    + String.join(",", Collections.nCopies(meta.getColumnCount() + 2, "?")) + ")";
                try (PreparedStatement write = local.prepareStatement(insert)) {
                    int count = 0;
                    LocalDateTime now = LocalDateTime.now();
                    while (rs.next()) {
                        int n = 1;
                        // 원본 문자열 컬럼의 JDBC 메타데이터가 VARBINARY인 경우에도 문자열로 읽는다.
                        // 로컬 이력 테이블은 초기화 때 원본 스키마의 SQL 데이터 타입으로 생성한다.
                        for (; n <= meta.getColumnCount(); n++) write.setString(n, rs.getString(n));
                        write.setString(n++, actor.getEmail());
                        write.setObject(n, now);
                        write.addBatch();
                        count++;
                    }
                    if (count != ids.size()) { local.rollback(); return false; }
                    write.executeBatch();
                }
                local.commit();
                return true;
            } catch (SQLException e) {
                local.rollback();
                if ("23505".equals(e.getSQLState())) return false; // 이미 이력에 있는 신청: 일괄 취소
                throw e;
            }
        }
    }
}
