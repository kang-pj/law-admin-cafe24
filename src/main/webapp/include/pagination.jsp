<%@ page pageEncoding="UTF-8" %>
<%--
    공통 페이징 (정적 include 전용)
    include 전에 아래 변수가 선언되어 있어야 함
      - currentPage   : 현재 페이지 (int/Integer)
      - totalPages    : 전체 페이지 수 (int/Integer)
      - pageLinkPrefix: 페이지 번호 앞까지의 링크 (예: "?type=INQ&page=")
    버튼
      <<, >> : 10페이지 이동 (범위 밖이면 첫/마지막 페이지)
      <, >   : 1페이지 이동
      번호   : 10개 단위 묶음 (1~10, 11~20 ...)
--%>
<%
    int pgCur = currentPage;
    int pgTotal = totalPages;
    if (pgCur < 1) pgCur = 1;
    if (pgCur > pgTotal) pgCur = pgTotal;
    int pgBlockStart = ((pgCur - 1) / 10) * 10 + 1;
    int pgBlockEnd = Math.min(pgBlockStart + 9, pgTotal);
    int pgPrev10 = Math.max(pgCur - 10, 1);
    int pgNext10 = Math.min(pgCur + 10, pgTotal);
%>
<div class="pagination">
    <% if (pgCur > 1) { %>
        <a href="<%= pageLinkPrefix %><%= pgPrev10 %>" title="10페이지 이전">&laquo;</a>
        <a href="<%= pageLinkPrefix %><%= pgCur - 1 %>" title="이전 페이지">&lsaquo;</a>
    <% } else { %>
        <span class="disabled">&laquo;</span>
        <span class="disabled">&lsaquo;</span>
    <% } %>

    <% for (int pgI = pgBlockStart; pgI <= pgBlockEnd; pgI++) {
           if (pgI == pgCur) { %>
        <span class="active"><%= pgI %></span>
    <%     } else { %>
        <a href="<%= pageLinkPrefix %><%= pgI %>"><%= pgI %></a>
    <%     }
       } %>

    <% if (pgCur < pgTotal) { %>
        <a href="<%= pageLinkPrefix %><%= pgCur + 1 %>" title="다음 페이지">&rsaquo;</a>
        <a href="<%= pageLinkPrefix %><%= pgNext10 %>" title="10페이지 다음">&raquo;</a>
    <% } else { %>
        <span class="disabled">&rsaquo;</span>
        <span class="disabled">&raquo;</span>
    <% } %>
</div>
