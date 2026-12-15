package dao;

import model.Admin;
import model.AnomalyTab;
import model.IpListPage;
import model.IpListPage.Status;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class IpListDAO {
    private static final String BY_TYPE = " FROM blacklist WHERE list_type = ?";
    private static final String BY_COMPANY = " FROM company_blocked_ips WHERE company_id = ?";
    private static final String GLOBAL_PAGE = "SELECT id, ip_address, reason, is_blocked, detected_at" + BY_TYPE
        + " ORDER BY detected_at DESC, id DESC LIMIT ? OFFSET ?";
    private static final String COMPANY_PAGE = "SELECT id, ip_address, reason, is_active, created_at" + BY_COMPANY
        + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?";
    private final Connection conn;

    public IpListDAO(Connection conn) { this.conn = conn; }

    public IpListPage getPage(Admin viewer, AnomalyTab tab, int requestedPage, int pageSize) throws SQLException {
        if (tab == null || !tab.canReadIpList(viewer)) throw new SecurityException("IP 목록 조회 권한이 없습니다.");
        boolean global = "MASTER".equals(viewer.getRole());
        String filterValue = global ? tab.listType() : viewer.getCompanyId();
        long count;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + (global ? BY_TYPE : BY_COMPANY))) {
            ps.setString(1, filterValue);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                count = rs.getLong(1);
            }
        }
        int pages = (int) Math.ceil((double) count / pageSize);
        int page = Math.max(1, Math.min(requestedPage, pages));
        if (count == 0) return new IpListPage(0, page, 0, List.of());

        List<IpListPage.Entry> entries = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(global ? GLOBAL_PAGE : COMPANY_PAGE)) {
            ps.setString(1, filterValue);
            ps.setInt(2, pageSize);
            ps.setLong(3, (long) (page - 1) * pageSize);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new IpListPage.Entry(rs.getLong("id"), rs.getString("ip_address"),
                        rs.getString("reason"), readStatus(rs, global), rs.getTimestamp(global ? "detected_at" : "created_at")));
                }
            }
        }
        return new IpListPage(count, page, pages, entries);
    }

    private static Status readStatus(ResultSet rs, boolean global) throws SQLException {
        if (global) {
            boolean blocked = rs.getBoolean("is_blocked");
            if (rs.wasNull()) return Status.UNKNOWN;
            return blocked ? Status.BLOCKED : Status.UNBLOCKED;
        }
        String active = rs.getString("is_active");
        if ("Y".equals(active)) return Status.ACTIVE;
        if ("N".equals(active)) return Status.INACTIVE;
        return Status.UNKNOWN;
    }
}
