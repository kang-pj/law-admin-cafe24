package dao;

import model.Admin;
import model.AnomalyTab;
import model.IpListPage;
import model.IpListPage.Entry;
import model.IpListPage.Source;
import model.IpListPage.Status;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import static model.AnomalyTab.BLACKLIST;
import static model.AnomalyTab.WHITELIST;

/** Standalone Java 17 regression. Run main with H2 2.2.220 on the classpath; no application DB configuration. */
public class IpListDAORegression {
    private static final String SHARED_IP = "192.0.2.1";
    private static final String TIE = "2025-01-05 10:11:12";

    public static void main(String[] args) throws SQLException {
        checkJsonName();
        Admin a = viewer("ADMIN", "CO-A"), b = viewer("ADMIN", "CO-B"), empty = viewer("ADMIN", "CO-C");
        Admin master = viewer("MASTER", "CO-B");
        checkAccess(a, master);
        // Unnamed private in-memory DB: this connection cannot share data with another run.
        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:;MODE=MariaDB");
             Statement sql = conn.createStatement()) {
            sql.execute("""
                CREATE TABLE blacklist (id BIGINT PRIMARY KEY, list_type VARCHAR(20), ip_address VARCHAR(45),
                    reason VARCHAR(80), is_blocked TINYINT(1), detected_at TIMESTAMP,
                    request_data TEXT, detected_pattern VARCHAR(100), blocked_by VARCHAR(50), memo TEXT)
                """);
            sql.execute("""
                CREATE TABLE company_blocked_ips (id BIGINT PRIMARY KEY, company_id VARCHAR(20), ip_address VARCHAR(45),
                    reason VARCHAR(80), is_active CHAR(1), created_at TIMESTAMP)
                """);
            sql.executeUpdate("""
                INSERT INTO blacklist (id, list_type, ip_address, reason, is_blocked, detected_at) VALUES
                    (70, 'blacklist', '192.0.2.1', 'unowned blacklist', 1, '2025-01-09 09:00:00'),
                    (71, 'whitelist', '192.0.2.1', 'unowned whitelist', 0, '2025-01-08 09:00:00')
                """);
            sql.executeUpdate("""
                INSERT INTO company_blocked_ips VALUES
                    (20, 'CO-A', '192.0.2.1', 'A paused', 'N', '2025-01-05 10:11:12'),
                    (2,  'CO-B', '192.0.2.1', 'B active', 'Y', '2025-01-08 11:00:00'),
                    (5,  'CO-A', '198.51.100.5', 'A active', 'Y', '2025-01-07 06:00:00'),
                    (4,  'CO-A', '203.0.113.4', NULL, NULL, NULL)
                """);
            Entry globalBlack = record(70, SHARED_IP, "unowned blacklist", Status.BLOCKED, "2025-01-09 09:00:00");
            Entry globalWhite = record(71, SHARED_IP, "unowned whitelist", Status.UNBLOCKED, "2025-01-08 09:00:00");
            Entry aActive = policy(5, "198.51.100.5", "A active", Status.ACTIVE, "2025-01-07 06:00:00");
            Entry aPaused = policy(20, SHARED_IP, "A paused", Status.INACTIVE, TIE);
            Entry aNoDate = policy(4, "203.0.113.4", null, Status.UNKNOWN, null);
            Entry bActive = policy(2, SHARED_IP, "B active", Status.ACTIVE, "2025-01-08 11:00:00");

            IpListDAO dao = new IpListDAO(conn);
            page(dao.getPage(a, BLACKLIST, 1, 2), 3, 1, 2, true, aActive, aPaused);
            page(dao.getPage(a, BLACKLIST, 2, 2), 3, 2, 2, true, aNoDate);
            page(dao.getPage(empty, BLACKLIST, 1, 2), 0, 1, 0, true);
            page(dao.getPage(master, BLACKLIST, 1, 2), 1, 1, 1, false, globalBlack);
            page(dao.getPage(master, WHITELIST, 1, 2), 1, 1, 1, false, globalWhite);
            sql.execute("ALTER TABLE company_blocked_ips RENAME COLUMN is_active TO unrelated_flag");
            expectColumnError(dao, a);
            sql.execute("ALTER TABLE company_blocked_ips RENAME COLUMN unrelated_flag TO is_active");

            sql.execute("ALTER TABLE blacklist ADD COLUMN company_id VARCHAR(20)");
            page(dao.getPage(a, BLACKLIST, 1, 10), 3, 1, 1, false, aActive, aPaused, aNoDate);
            sql.executeUpdate("""
                INSERT INTO blacklist (id, list_type, ip_address, reason, is_blocked, detected_at, company_id,
                                          request_data, detected_pattern, blocked_by, memo) VALUES
                    (19, 'blacklist', '192.0.2.1', 'A unblocked', 0, '2025-01-05 10:11:12', 'CO-A', NULL, NULL, NULL, NULL),
                    (21, 'blacklist', '192.0.2.1', 'B unblocked', 0, '2025-01-06 01:02:03', 'CO-B', NULL, NULL, NULL, NULL),
                    (23, 'whitelist', '192.0.2.1', 'A whitelist', 1, '2025-01-10 02:00:00', 'CO-A', NULL, NULL, NULL, NULL),
                    (20, 'blacklist', '192.0.2.1', 'A blocked', 1, '2025-01-05 10:11:12', 'CO-A',
                     '{"name":"A&B","message":"hello"}', 'SQL_INJECTION', 'AUTO', '테스트 메모'),
                    (24, 'whitelist', '192.0.2.1', 'B whitelist', NULL, '2025-01-03 03:00:00', 'CO-B', NULL, NULL, NULL, NULL),
                    (22, 'blacklist', '198.51.100.22', 'A unknown', NULL, '2025-01-02 04:00:00', 'CO-A', NULL, NULL, NULL, NULL)
                """);
            Entry aBlocked = new Entry(20, SHARED_IP, "A&B", "SQL 인젝션", "A blocked", "AUTO", "테스트 메모", Source.IP_LIST, Status.BLOCKED, Timestamp.valueOf(TIE));
            Entry aUnblocked = record(19, SHARED_IP, "A unblocked", Status.UNBLOCKED, TIE);
            Entry aUnknown = record(22, "198.51.100.22", "A unknown", Status.UNKNOWN, "2025-01-02 04:00:00");
            Entry bUnblocked = record(21, SHARED_IP, "B unblocked", Status.UNBLOCKED, "2025-01-06 01:02:03");
            Entry aWhite = record(23, SHARED_IP, "A whitelist", Status.BLOCKED, "2025-01-10 02:00:00");
            Entry bWhite = record(24, SHARED_IP, "B whitelist", Status.UNKNOWN, "2025-01-03 03:00:00");

            // Both sources contain id 20 at TIE with the same IP. They straddle the first page boundary.
            page(dao.getPage(a, BLACKLIST, -2, 2), 6, 1, 3, false, aActive, aBlocked);
            page(dao.getPage(a, BLACKLIST, 2, 2), 6, 2, 3, false, aPaused, aUnblocked);
            page(dao.getPage(a, BLACKLIST, 99, 2), 6, 3, 3, false, aUnknown, aNoDate);
            page(dao.getPage(a, BLACKLIST, 1, 10), 6, 1, 1, false, aActive, aBlocked, aPaused, aUnblocked, aUnknown, aNoDate);
            page(dao.getPage(b, BLACKLIST, 1, 10), 2, 1, 1, false, bActive, bUnblocked);
            page(dao.getPage(empty, BLACKLIST, 99, 2), 0, 1, 0, false);
            page(dao.getPage(master, BLACKLIST, 1, 3), 5, 1, 2, false, globalBlack, bUnblocked, aBlocked);
            page(dao.getPage(master, BLACKLIST, 2, 3), 5, 2, 2, false, aUnblocked, aUnknown);
            page(dao.getPage(master, WHITELIST, 1, 10), 3, 1, 1, false, aWhite, globalWhite, bWhite);

            sql.execute("ALTER TABLE blacklist RENAME COLUMN list_type TO unrelated_type");
            expectColumnError(dao, a);
        }
        System.out.println("PASS: tenant isolation, mixed-source fields and paging, MASTER lists, access rules and migration handling");
    }

    private static Admin viewer(String role, String company) {
        Admin admin = new Admin();
        admin.setRole(role);
        admin.setCompanyId(company);
        return admin;
    }

    private static void checkAccess(Admin affiliated, Admin master) throws SQLException {
        for (AnomalyTab tab : AnomalyTab.values()) {
            denied(viewer("USER", "CO-A"), tab);
            denied(viewer("ADMIN", null), tab);
            denied(viewer("ADMIN", " "), tab);
            denied(null, tab);
        }
        denied(affiliated, WHITELIST);
        denied(affiliated, AnomalyTab.CAPTCHA_HISTORY);
        denied(master, AnomalyTab.CAPTCHA_HISTORY);
    }

    private static void denied(Admin viewer, AnomalyTab tab) throws SQLException {
        try {
            new IpListDAO(null).getPage(viewer, tab, 1, 10); // Denial must precede DB access.
            throw new AssertionError("Unexpected permission for " + tab);
        } catch (SecurityException expected) { }
    }

    private static void expectColumnError(IpListDAO dao, Admin viewer) throws SQLException {
        try {
            dao.getPage(viewer, BLACKLIST, 1, 2);
            throw new AssertionError("Unrelated missing column was ignored");
        } catch (SQLException e) {
            if (!"42S22".equals(e.getSQLState())) throw e;
        }
    }

    private static Entry record(long id, String ip, String reason, Status status, String time) {
        return new Entry(id, ip, reason, Source.IP_LIST, status, Timestamp.valueOf(time));
    }

    private static Entry policy(long id, String ip, String reason, Status status, String time) {
        return new Entry(id, ip, null, "수동 차단 정책", reason, null, null, Source.COMPANY_POLICY, status, time == null ? null : Timestamp.valueOf(time));
    }

    private static void page(IpListPage actual, long count, int current, int pages, boolean pending, Entry... entries) {
        IpListPage expected = new IpListPage(count, current, pages, List.of(entries), pending);
        if (!expected.equals(actual)) throw new AssertionError("Expected: " + expected + "\nActual:   " + actual);
    }

    private static void checkJsonName() {
        String json = "{\"name\":\"A\\u0042\\n\\\"Q\\\"\","
            + "\"message\":\"{\\\"name\\\":\\\"wrong\\\"}\","
            + "\"nested\":{\"name\":\"also wrong\"}}";
        String expected = "AB\n\"Q\"";
        if (!expected.equals(util.JsonFieldReader.topLevelString(json, "name"))) {
            throw new AssertionError("Top-level name extraction failed");
        }
        if (util.JsonFieldReader.topLevelString("{\"phone\":\"010\"}", "name") != null) {
            throw new AssertionError("Absent name should be null");
        }
        if (util.JsonFieldReader.topLevelString("not json", "name") != null) {
            throw new AssertionError("Invalid JSON should be null");
        }
        if (util.JsonFieldReader.topLevelString(json, "message") == null) {
            throw new AssertionError("Escaped message should be readable");
        }
    }
}
