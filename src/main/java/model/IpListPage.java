package model;
import java.sql.Timestamp;
import java.util.List;
public record IpListPage(long totalCount, int currentPage, int totalPages, List<Entry> entries,
                         boolean companyBlacklistPending) {
    public record Entry(long id, String ipAddress, String registeredName, String anomaly,
                        String reason, String handledBy, String memo, Source source,
                        Status status, Timestamp recordedAt) {
        public Entry(long id, String ipAddress, String reason, Source source, Status status, Timestamp recordedAt) {
            this(id, ipAddress, null, null, reason, null, null, source, status, recordedAt);
        }
    }
    public enum Source {
        IP_LIST("IP 목록", "탐지"), COMPANY_POLICY("업체 차단 정책", "등록");
        private final String label;
        private final String dateLabel;
        Source(String label, String dateLabel) { this.label = label; this.dateLabel = dateLabel; }
        public String getLabel() { return label; }
        public String getDateLabel() { return dateLabel; }
    }
    public enum Status {
        BLOCKED("차단"), UNBLOCKED("미차단"), ACTIVE("활성 (Y)"), INACTIVE("비활성 (N)"), UNKNOWN("미기록");
        private final String label;
        Status(String label) { this.label = label; }
        public String getLabel() { return label; }
    }
}
