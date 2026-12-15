package dao;

import model.InquiryMemo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InquiryMemoDAO {
    private final Connection conn;
    private final InquiryHistoryDAO history;
    
    public InquiryMemoDAO(Connection conn) {
        this.conn = conn;
        this.history = new InquiryHistoryDAO(conn);
    }

    private String visibleParent() throws SQLException {
        return "EXISTS (SELECT 1 FROM inquiries i WHERE i.id = inquiry_memos.inquiry_id AND "
            + history.visibleInquiry() + ")";
    }
    
    // 메모 목록 조회
    public List<InquiryMemo> getListByInquiryId(int inquiryId) throws SQLException {
        List<InquiryMemo> list = new ArrayList<>();
        String sql = "SELECT * FROM inquiry_memos WHERE inquiry_id = ? AND " + visibleParent() + " ORDER BY created_at DESC";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, inquiryId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                InquiryMemo memo = new InquiryMemo();
                memo.setId(rs.getInt("id"));
                memo.setInquiryId(rs.getInt("inquiry_id"));
                memo.setAdminId(rs.getString("admin_id"));
                memo.setAdminName(rs.getString("admin_name"));
                memo.setContent(rs.getString("content"));
                memo.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(memo);
            }
        }
        return list;
    }
    
    // 메모 추가
    public boolean insert(InquiryMemo memo) throws SQLException {
        String sql = "INSERT INTO inquiry_memos (inquiry_id, admin_id, admin_name, content, created_at) " +
                     "SELECT i.id, ?, ?, ?, NOW() FROM inquiries i WHERE i.id = ? AND " + history.visibleInquiry();
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, memo.getAdminId());
            pstmt.setString(2, memo.getAdminName());
            pstmt.setString(3, memo.getContent());
            pstmt.setInt(4, memo.getInquiryId());
            return pstmt.executeUpdate() > 0;
        }
    }
    
    // 메모 수정
    public boolean update(int id, String content) throws SQLException {
        String sql = "UPDATE inquiry_memos SET content = ? WHERE id = ? AND " + visibleParent();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, content);
            pstmt.setInt(2, id);
            return pstmt.executeUpdate() > 0;
        }
    }
    
    // 메모 삭제
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM inquiry_memos WHERE id = ? AND " + visibleParent();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
    
    // 메모 개수 조회
    public int getCountByInquiryId(int inquiryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM inquiry_memos WHERE inquiry_id = ? AND " + visibleParent();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, inquiryId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }
}
