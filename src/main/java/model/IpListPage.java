package model;

import java.sql.Timestamp;
import java.util.List;

public record IpListPage(long totalCount, int currentPage, int totalPages, List<Entry> entries) {
    public record Entry(long id, String ipAddress, String reason, Status status, Timestamp recordedAt) {}

    public enum Status {
        BLOCKED("차단"), UNBLOCKED("미차단"), ACTIVE("활성 (Y)"), INACTIVE("비활성 (N)"), UNKNOWN("미기록");

        private final String label;
        Status(String label) { this.label = label; }
        public String getLabel() { return label; }
    }
}
