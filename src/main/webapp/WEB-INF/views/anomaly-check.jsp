<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="model.IpListPage" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setLocale value="ko_KR" scope="page"/>
<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${anomalyTab.label}"/> | 이상체크</title>
    <link rel="stylesheet" href="<c:url value='/css/common.css'/>">
    <style>
        .anomaly-scope { margin: 0 0 12px; color: #495057; }
        .anomaly-scroll { overflow-x: auto; }
        .anomaly-table th, .anomaly-table time { white-space: nowrap; }
        .anomaly-table td { overflow-wrap: anywhere; }
        .anomaly-table th:nth-child(3) { width: auto; }
        .anomaly-notice, .anomaly-table .empty { padding: 24px; color: #495057; text-align: center; }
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
        <h2 class="page-title"><c:out value="${anomalyTab.label}"/></h2>
        <% AnomalyTab tab = (AnomalyTab) request.getAttribute("anomalyTab");
           boolean companyScoped = request.getAttribute("anomalyCompanyId") != null;
           IpListPage ipList = (IpListPage) request.getAttribute("ipList");
           if (!companyScoped && tab != AnomalyTab.CAPTCHA_HISTORY) { %>
            <p class="anomaly-scope">조회 범위: 전역 IP 목록</p>
        <% }
           if (tab == AnomalyTab.CAPTCHA_HISTORY) { %>
            <p class="board-preview anomaly-notice">캡챠 이력 데이터가 아직 연결되지 않았습니다.</p>
        <% } else if (companyScoped && tab == AnomalyTab.WHITELIST) { %>
            <p class="board-preview anomaly-notice">업체 화이트리스트 데이터가 아직 연결되지 않았습니다.</p>
        <% } else if (ipList == null) { %>
            <p class="board-preview anomaly-notice">IP 목록 저장소가 아직 준비되지 않았습니다.</p>
        <% } else { %>
            <% if (companyScoped && ipList.companyBlacklistPending()) { %>
                <p class="anomaly-notice">업체별 블랙리스트는 저장소 업데이트 후 조회할 수 있습니다. 현재 등록된 차단 정책만 표시합니다.</p>
            <% } %>
            <section class="board-preview" aria-label="IP 목록">
                <div class="board-header">
                    <h3>총 <strong><c:out value="${ipList.totalCount()}"/></strong>건</h3>
                    <%@ include file="/include/page-size.jsp" %>
                </div>
                <div class="anomaly-scroll">
                    <table class="board-table anomaly-table" aria-label="<c:out value='${anomalyTab.label}'/>">
                        <thead><tr>
                            <th scope="col">번호</th><th scope="col">IP 주소</th><th scope="col">사유</th>
                            <% if (companyScoped) { %><th scope="col">출처</th><% } %>
                            <th scope="col"><%= companyScoped ? "상태" : "차단 여부" %></th>
                            <th scope="col" aria-sort="descending">기록 일시</th>
                        </tr></thead>
                        <tbody>
                            <c:forEach var="entry" items="${ipList.entries()}">
                                <tr>
                                    <td><c:out value="${entry.id()}"/></td>
                                    <td><c:out value="${entry.ipAddress()}"/></td>
                                    <td><c:out value="${entry.reason()}"/></td>
                                    <% if (companyScoped) { %><td><c:out value="${entry.source().label}"/></td><% } %>
                                    <td><c:out value="${entry.status().label}"/></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${entry.recordedAt() ne null}">
                                                <% if (companyScoped) { %><c:out value="${entry.source().dateLabel}"/>: <% } %>
                                                <time><fmt:formatDate value="${entry.recordedAt()}" pattern="yyyy-MM-dd HH:mm:ss"/></time>
                                            </c:when>
                                            <c:otherwise>미기록</c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty ipList.entries()}">
                                <tr><td colspan="<%= companyScoped ? 6 : 5 %>" class="empty">등록된 항목이 없습니다.</td></tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
                <% int totalPages = ipList.totalPages();
                   if (totalPages > 1) {
                       int currentPage = ipList.currentPage();
                       String pageLinkPrefix = "?size=" + (Integer) request.getAttribute("pageSize") + "&amp;page="; %>
                    <%@ include file="/include/pagination.jsp" %>
                <% } %>
            </section>
        <% } %>
    </main>
</body>
</html>
