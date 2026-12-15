package model;

import java.sql.Timestamp;
import java.util.List;

/** 삭제 시점의 스냅샷에서 목록에 필요한 필드만 가져온다. */
public record InquiryHistoryPage(long totalCount, int currentPage, int totalPages, List<Entry> entries) {
    public record Entry(long id, String companyId, String title, String applicantName,
                        Timestamp createdAt, String deletedBy, Timestamp deletedAt) {}
}
