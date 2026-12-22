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
        .anomaly-table {
            width: 100%;
            table-layout: fixed;
        }
        .anomaly-table th, .anomaly-table td {
            overflow: hidden;
            white-space: nowrap;
            text-overflow: ellipsis;
        }
        .anomaly-table th { user-select: none; }
        .anomaly-table td.num { text-align: center; font-variant-numeric: tabular-nums; }
        .anomaly-table .cell {
            display: block;
            overflow: hidden;
            white-space: nowrap;
            text-overflow: ellipsis;
        }
        .anomaly-table .anomaly-tag {
            display: block;
            overflow: hidden;
            color: #a61e35;
            font-weight: 500;
            white-space: nowrap;
            text-overflow: ellipsis;
        }
        .anomaly-table time { font-variant-numeric: tabular-nums; }
        .anomaly-table .muted { color: #adb5bd; }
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
                    <table class="board-table anomaly-table<%= companyScoped ? " company-table" : "" %>"
                           aria-label="<c:out value='${anomalyTab.label}'/>">
                        <colgroup>
                            <% if (companyScoped) { %>
                            <col style="width:5%"><col style="width:11%"><col style="width:8%">
                            <col style="width:10%"><col style="width:20%"><col style="width:8%">
                            <col style="width:8%"><col style="width:10%"><col style="width:12%">
                            <col style="width:8%">
                            <% } else { %>
                            <col style="width:6%"><col style="width:12%"><col style="width:9%">
                            <col style="width:11%"><col style="width:22%"><col style="width:9%">
                            <col style="width:9%"><col style="width:11%"><col style="width:11%">
                            <% } %>
                        </colgroup>
                        <thead><tr>
                            <th scope="col">번호</th><th scope="col">IP 주소</th><th scope="col">신청자 이름</th>
                            <th scope="col">이상 징후</th><th scope="col">사유</th>
                            <th scope="col"><%= companyScoped ? "상태" : "차단 여부" %></th>
                            <th scope="col">처리 주체</th><th scope="col">메모</th>
                            <th scope="col" aria-sort="descending">기록 일시</th>
                            <% if (companyScoped) { %><th scope="col">출처</th><% } %>
                        </tr></thead>
                        <tbody>
                            <c:forEach var="entry" items="${ipList.entries()}">
                                <tr>
                                    <td class="num"><c:out value="${entry.id()}"/></td>
                                    <td><span class="cell" title="<c:out value='${entry.ipAddress()}'/>"><c:out value="${entry.ipAddress()}"/></span></td>
                                    <td><span class="cell" title="<c:out value='${entry.registeredName()}'/>"><c:out value='${entry.registeredName()}' default='-'/></span></td>
                                    <td><span class="anomaly-tag" title="<c:out value='${entry.anomaly()}'/>"><c:out value='${entry.anomaly()}' default='-'/></span></td>
                                    <td><span class="cell" title="<c:out value='${entry.reason()}'/>"><c:out value='${entry.reason()}' default='-'/></span></td>
                                    <td><span class="cell"><c:out value="${entry.status().label}"/></span></td>
                                    <td><span class="cell" title="<c:out value='${entry.handledBy()}'/>"><c:out value='${entry.handledBy()}' default='-'/></span></td>
                                    <td><span class="cell" title="<c:out value='${entry.memo()}'/>"><c:out value='${entry.memo()}' default='-'/></span></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${entry.recordedAt() ne null}">
                                                <% if (companyScoped) { %><span class="muted"><c:out value="${entry.source().dateLabel}"/>:</span> <% } %>
                                                <time><fmt:formatDate value="${entry.recordedAt()}" pattern="yyyy-MM-dd HH:mm:ss"/></time>
                                            </c:when>
                                            <c:otherwise><span class="muted">미기록</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <% if (companyScoped) { %><td><span class="cell"><c:out value="${entry.source().label}"/></span></td><% } %>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty ipList.entries()}">
                                <tr><td colspan="<%= companyScoped ? 10 : 9 %>" class="empty">등록된 항목이 없습니다.</td></tr>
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
