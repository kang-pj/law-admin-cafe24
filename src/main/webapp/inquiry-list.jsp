<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="model.Admin, model.Inquiry, java.util.List, java.net.URLEncoder, java.nio.charset.StandardCharsets" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    Admin admin = (Admin) session.getAttribute("admin");
    if (admin == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    
    @SuppressWarnings("unchecked")
    List<Inquiry> inquiryList = (List<Inquiry>) request.getAttribute("inquiryList");
    Integer currentPage = (Integer) request.getAttribute("currentPage");
    Integer totalPages = (Integer) request.getAttribute("totalPages");
    Integer totalCount = (Integer) request.getAttribute("totalCount");
    String type = (String) request.getAttribute("type");
    
    boolean archiveEnabled = request.getAttribute("archiveToken") != null;
    String pageTitle = "전체 게시판";
    if ("INQ".equals(type)) pageTitle = "문의 게시판";
    else if ("SELF".equals(type)) pageTitle = "자가진단 게시판";
    else if ("KAKAO".equals(type)) pageTitle = "카카오 문의";
    else if ("EMAIL".equals(type)) pageTitle = "이메일 문의";
    else if ("CALL".equals(type)) pageTitle = "전화 유입";
    else if ("ETC".equals(type)) pageTitle = "기타 문의";
%>
<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= pageTitle %></title>
    <style>
        <%@ include file="/css/common.css" %>
    </style>
    <style>
        .content-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 20px;
        }
        
        .filter-tabs {
            display: flex;
            gap: 8px;
            margin-bottom: 16px;
        }
        
        .filter-tabs a {
            padding: 8px 16px;
            background: white;
            color: #495057;
            text-decoration: none;
            border-radius: 6px;
            border: 1px solid #dee2e6;
            font-size: 14px;
            transition: all 0.2s;
        }
        
        .filter-tabs a:hover {
            background: #f8f9fa;
        }
        
        .filter-tabs a.active {
            background: #1971c2;
            color: white;
            border-color: #1971c2;
        }
        
        .search-box {
            display: flex;
            gap: 8px;
            margin-bottom: 16px;
        }
        
        .search-box select,
        .search-box input {
            padding: 8px 12px;
            border: 1px solid #dee2e6;
            border-radius: 6px;
            font-size: 14px;
        }
        
        .search-box input {
            width: 300px;
        }
        
        .search-box button {
            padding: 8px 16px;
            background: #495057;
            color: white;
            border: none;
            border-radius: 6px;
            cursor: pointer;
        }
        
        .search-box button:hover {
            background: #343a40;
        }
        
        .board-container {
            background: white;
            border-radius: 8px;
            border: 1px solid #e9ecef;
            overflow: hidden;
        }
        
        .board-stats {
            padding: 12px 20px;
            background: #f8f9fa;
            border-bottom: 1px solid #e9ecef;
            font-size: 13px;
            color: #6c757d;
        }
        
        .list-table {
            width: 100%;
            border-collapse: collapse;
        }
        
        .list-table thead {
            background: #f8f9fa;
            border-bottom: 2px solid #dee2e6;
        }
        
        .list-table th {
            padding: 14px 12px;
            font-size: 13px;
            font-weight: 600;
            color: #495057;
            text-align: center;
        }
        
        .list-table th:nth-child(1) { width: 80px; }
        .list-table th:nth-child(2) { width: 100px; }
        .list-table th:nth-child(3) { text-align: left; }
        .list-table th:nth-child(4) { width: 120px; text-align: left; }
        .list-table th:nth-child(5) { width: 100px; }
        .list-table th:nth-child(6) { width: 100px; }
        .list-table th:nth-child(7) { width: 120px; }
        
        .list-table td {
            padding: 14px 12px;
            font-size: 14px;
            color: #495057;
            border-bottom: 1px solid #f1f3f5;
            text-align: center;
        }
        
        .list-table td:nth-child(3) {
            text-align: left;
        }
        
        .list-table td:nth-child(4) {
            text-align: left;
        }
        
        .list-table td a {
            color: #212529;
            text-decoration: none;
            transition: color 0.2s;
        }
        
        .list-table td a:hover {
            color: #1971c2;
        }
        
        .list-table tbody tr:hover {
            background: #f8f9fa;
        }
        
        .type-badge {
            display: inline-block;
            padding: 4px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 500;
        }
        
        .type-inq { background: #e7f5ff; color: #1971c2; }
        .type-self { background: #fff3cd; color: #856404; }
        .type-kakao { background: #fff3bf; color: #856404; }
        .type-email { background: #d1e7dd; color: #0f5132; }
        .type-etc { background: #e2e3e5; color: #383d41; }
        
        .status-badge {
            display: inline-block;
            padding: 4px 10px;
            border-radius: 12px;
            font-size: 11px;
            font-weight: 600;
            border: 1.5px solid;
        }
        
        .status-pending { 
            background: #fff9e6; 
            color: #d97706; 
            border-color: #fbbf24;
        }
        .status-processing { 
            background: #e0f2fe; 
            color: #0369a1; 
            border-color: #38bdf8;
        }
        .status-completed { 
            background: #dcfce7; 
            color: #15803d; 
            border-color: #4ade80;
        }
        
        .read-badge {
            font-size: 12px;
            color: #6c757d;
        }
        
        .read-badge.unread {
            color: #dc3545;
            font-weight: 600;
        }
        
        .memo-count {
            display: inline-block;
            margin-left: 6px;
            color: #1971c2;
            font-size: 12px;
            font-weight: 600;
        }
        
        .archive-tools button {
            padding: 6px 12px;
            background: #fff;
            color: #495057;
            border: 1px solid #ced4da;
            border-radius: 4px;
            cursor: pointer;
        }
        .archive-tools .archive-start { color: #a61e35; }
        .archive-tools .archive-submit { background: #a61e35; color: #fff; border-color: #a61e35; }
        .archive-tools button:disabled { opacity: .5; cursor: not-allowed; }
        .archive-check { display: none; }
        .archive-mode .archive-check { display: inline-block; accent-color: #a61e35; }
        .archive-mode tr[data-inquiry] { cursor: pointer; }
        .archive-mode .list-table tr.is-selected,
        .archive-mode .list-table tr.is-selected:hover { background: #ffebee; }
        .archive-message:not(:empty) { padding: 10px 20px; color: #495057; font-size: 14px; }
        .pagination {
            display: flex;
            justify-content: center;
            gap: 4px;
            padding: 20px;
        }
        
        .pagination a,
        .pagination span {
            padding: 8px 12px;
            border: 1px solid #dee2e6;
            border-radius: 4px;
            color: #495057;
            text-decoration: none;
            font-size: 14px;
        }
        
        .pagination a:hover {
            background: #f8f9fa;
        }
        
        .pagination .active {
            background: #1971c2;
            color: white;
            border-color: #1971c2;
        }
    </style>
</head>
<body>
    <%@ include file="/include/header.jsp" %>
    <%@ include file="/include/sidebar.jsp" %>
    
    <!-- 메인 컨텐츠 -->
    <div class="main-content">
        <div class="content-header">
            <h2 class="page-title"><%= pageTitle %></h2>
        </div>
        
        <!-- 필터 탭 -->
        <div class="filter-tabs">
            <a href="<%= request.getContextPath() %>/admin/inquiry/list" 
               class="<%= type == null ? "active" : "" %>">전체</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?type=INQ" 
               class="<%= "INQ".equals(type) ? "active" : "" %>">문의</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?type=SELF" 
               class="<%= "SELF".equals(type) ? "active" : "" %>">자가진단</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?type=KAKAO" 
               class="<%= "KAKAO".equals(type) ? "active" : "" %>">카카오</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?type=EMAIL" 
               class="<%= "EMAIL".equals(type) ? "active" : "" %>">이메일</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?type=ETC" 
               class="<%= "ETC".equals(type) ? "active" : "" %>">기타</a>
        </div>
        
        <!-- MASTER 전용 업체 필터 -->
        <% if ("MASTER".equals(admin.getRole())) { 
            String companyFilter = request.getParameter("company");
        %>
        <div class="filter-tabs" style="margin-bottom: 16px;">
            <a href="<%= request.getContextPath() %>/admin/inquiry/list<%= type != null ? "?type=" + URLEncoder.encode(type, StandardCharsets.UTF_8) : "" %>"
               class="<%= companyFilter == null ? "active" : "" %>">전체 업체</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?<%= type != null ? "type=" + URLEncoder.encode(type, StandardCharsets.UTF_8) + "&" : "" %>company=COMP001"
               class="<%= "COMP001".equals(companyFilter) ? "active" : "" %>">법무법인 A</a>
            <a href="<%= request.getContextPath() %>/admin/inquiry/list?<%= type != null ? "type=" + URLEncoder.encode(type, StandardCharsets.UTF_8) + "&" : "" %>company=COMP002"
               class="<%= "COMP002".equals(companyFilter) ? "active" : "" %>">법무법인 B</a>
        </div>
        <% } %>
        
        <!-- 검색 -->
        <div class="search-box">
            <select>
                <option value="all">전체</option>
                <option value="title">제목</option>
                <option value="name">작성자</option>
                <option value="email">이메일</option>
            </select>
            <input type="text" placeholder="검색어를 입력하세요">
            <button>검색</button>
        </div>
        
        <!-- 게시판 -->
        <div class="board-container">
            <div class="board-stats" style="display: flex; align-items: center; justify-content: space-between;">
                <span>전체 <strong><%= totalCount %></strong>건</span>
                <div class="list-tools archive-tools">
                    <% if (archiveEnabled) { %>
                    <button type="button" id="archive-start" class="archive-start">삭제</button>
                    <button type="button" id="archive-cancel" hidden>취소</button>
                    <button type="button" id="archive-submit" class="archive-submit" hidden disabled>선택한 0건 삭제</button>
                    <% } else if (admin.canArchiveInquiries()) { %>
                    <button type="button" class="archive-start" disabled aria-describedby="archive-unavailable">삭제</button>
                    <% } %>
                    <%@ include file="/include/page-size.jsp" %>
                </div>
            </div>
            
            <% if (!archiveEnabled && admin.canArchiveInquiries()) { %>
            <p id="archive-unavailable" class="archive-message">삭제 이력 저장소가 준비되지 않아 신청을 삭제할 수 없습니다.</p>
            <% } %>
            <% if (archiveEnabled && Boolean.TRUE.equals(request.getAttribute("localArchivePreview"))) { %>
            <p class="archive-message">로컬 미리보기: 삭제한 신청은 이 PC의 이력에만 저장되며 Cafe24 원본은 변경되지 않습니다.</p>
            <% } %>
            <% if (archiveEnabled) { %>
            <div class="archive-message" id="archive-message" role="status" aria-live="polite"
                 data-url="<%= request.getContextPath() %>/admin/inquiry/archive"
                 data-token="<%= request.getAttribute("archiveToken") %>" data-limit="<%= request.getAttribute("archiveLimit") %>"></div>
            <% } %>
            <table class="list-table">
                <thead>
                    <tr>
                        <th><% if (archiveEnabled) { %><input class="archive-check" id="archive-page" type="checkbox"
                            aria-label="현재 페이지 모두 선택" title="현재 페이지 모두 선택"><% } %> 번호</th>
                        <th>타입</th>
                        <th>제목</th>
                        <th>작성자</th>
                        <th>상태</th>
                        <th>읽음</th>
                        <th>작성일</th>
                    </tr>
                </thead>
                <tbody>
                    <% if (inquiryList != null && !inquiryList.isEmpty()) {
                        for (Inquiry inq : inquiryList) {
                            pageContext.setAttribute("boardInquiry", inq); %>
                    <tr data-inquiry="<%= inq.getId() %>">
                        <td><% if (archiveEnabled) { %><input type="checkbox" class="archive-check" value="<%= inq.getId() %>"
                            aria-label="신청 <%= inq.getId() %> 선택"><% } %> <%= inq.getId() %></td>
                        <td>
                            <span class="type-badge type-<c:out value="${boardInquiry.type.toLowerCase()}"/>">
                                <c:out value="${boardInquiry.typeLabel}"/>
                            </span>
                        </td>
                        <td>
                            <a href="<%= request.getContextPath() %>/admin/inquiry/detail?id=<%= inq.getId() %>">
                                <c:out value="${boardInquiry.title}"/>
                                <% if (inq.getMemoCount() > 0) { %>
                                    <span class="memo-count">[<%= inq.getMemoCount() %>]</span>
                                <% } %>
                            </a>
                        </td>
                        <td><c:out value="${boardInquiry.name}"/></td>
                        <td>
                            <span class="status-badge status-<c:out value="${boardInquiry.status}"/>">
                                <c:out value="${boardInquiry.statusLabel}"/>
                            </span>
                        </td>
                        <td>
                            <span class="read-badge <%= !inq.isRead() ? "unread" : "" %>">
                                <%= inq.isRead() ? "읽음" : "미읽음" %>
                            </span>
                        </td>
                        <td><%= new java.text.SimpleDateFormat("yyyy-MM-dd").format(inq.getCreatedAt()) %></td>
                    </tr>
                    <% }
                    } else { %>
                    <tr>
                        <td colspan="7" style="text-align: center; padding: 40px; color: #adb5bd;">
                            등록된 게시글이 없습니다.
                        </td>
                    </tr>
                    <% } %>
                </tbody>
            </table>
            
            <!-- 페이징 -->
            <% if (totalPages > 0) { 
                String companyFilter = request.getParameter("company");
                String pageParams = "";
                if (type != null) pageParams += "type=" + URLEncoder.encode(type, StandardCharsets.UTF_8);
                if (companyFilter != null) {
                    if (!pageParams.isEmpty()) pageParams += "&";
                    pageParams += "company=" + URLEncoder.encode(companyFilter, StandardCharsets.UTF_8);
                }
                if (!pageParams.isEmpty()) pageParams += "&";
            %>
            <% String pageLinkPrefix = "?" + pageParams + "page="; %>
            <%@ include file="/include/pagination.jsp" %>
            <% } %>
        </div>
    </div>
    <% if (archiveEnabled) { %>
    <script src="<%= request.getContextPath() %>/js/inquiry-archive.js"></script>
    <% } %>
</body>
</html>
