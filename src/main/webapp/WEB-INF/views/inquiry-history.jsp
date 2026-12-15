<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="model.InquiryHistoryPage" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setLocale value="ko_KR" scope="page"/>
<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>삭제 이력 | 관리자 시스템</title>
    <link rel="stylesheet" href="<c:url value='/css/common.css' />">
    <style>
        .history-scroll { overflow-x: auto; }
        .history-table th, .history-table time { white-space: nowrap; }
        .history-table th:nth-child(3) { width: auto; }
        .history-table td { overflow-wrap: anywhere; }
        .history-table td:nth-child(3) { min-width: 12em; }
        .history-notice, .history-table .history-empty { padding: 28px; color: #495057; text-align: center; }
        .pagination { display: flex; flex-wrap: wrap; justify-content: center; gap: 4px; padding: 16px; }
        .pagination a, .pagination span { padding: 6px 10px; border: 1px solid #dee2e6; border-radius: 4px; font-size: 14px; }
        .pagination a { color: #495057; text-decoration: none; }
        .pagination a:hover { background: #f8f9fa; }
        .pagination .active { color: white; background: #1971c2; border-color: #1971c2; }
    </style>
</head>
<body>
    <%@ include file="/include/header.jsp" %>
    <%@ include file="/include/sidebar.jsp" %>
    <main class="main-content">
        <h2 class="page-title">삭제 이력</h2>
        <c:if test="${localArchivePreview}">
            <p class="board-header">이 PC에서 기록한 삭제 이력입니다. Cafe24 원본은 변경되지 않습니다.</p>
        </c:if>
        <% InquiryHistoryPage history = (InquiryHistoryPage) request.getAttribute("history");
           if (history == null) { %>
            <p class="board-preview history-notice">삭제 이력 저장소가 아직 준비되지 않았습니다.</p>
        <% } else { %>
        <section class="board-preview" aria-label="신청 삭제 이력 목록">
            <div class="board-header">
                <h3>총 <strong><c:out value="${history.totalCount()}"/></strong>건</h3>
                <%@ include file="/include/page-size.jsp" %>
            </div>
            <div class="history-scroll">
                <table class="board-table history-table" aria-label="삭제된 신청 (최근 삭제순)">
                    <thead><tr>
                        <th scope="col">신청 번호</th><th scope="col">업체 코드</th><th scope="col">신청 제목</th>
                        <th scope="col">신청자</th><th scope="col">신청 일시</th>
                        <th scope="col">삭제자</th><th scope="col" aria-sort="descending">삭제 일시</th>
                    </tr></thead>
                    <tbody>
                        <c:forEach var="entry" items="${history.entries()}">
                            <tr>
                                <td><c:out value="${entry.id()}"/></td>
                                <td><c:out value="${entry.companyId()}" default="미지정"/></td>
                                <td><c:out value="${empty entry.title() ? '제목 없음' : entry.title()}"/></td>
                                <td><c:out value="${entry.applicantName()}" default="-"/></td>
                                <td><time><fmt:formatDate value="${entry.createdAt()}" pattern="yyyy-MM-dd HH:mm:ss"/></time></td>
                                <td><c:out value="${entry.deletedBy()}"/></td>
                                <td><time><fmt:formatDate value="${entry.deletedAt()}" pattern="yyyy-MM-dd HH:mm:ss"/></time></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty history.entries()}">
                            <tr><td colspan="7" class="history-empty">삭제 이력이 없습니다.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
            <% int totalPages = history.totalPages();
               if (totalPages > 1) {
                   int currentPage = history.currentPage();
                   String pageLinkPrefix = "?size=" + (Integer) request.getAttribute("pageSize") + "&amp;page="; %>
                <%@ include file="/include/pagination.jsp" %>
            <% } %>
        </section>
        <% } %>
    </main>
</body>
</html>
