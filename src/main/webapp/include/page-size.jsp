<%@ page pageEncoding="UTF-8" %>
<%--
    페이지당 노출 개수 선택 (정적 include 전용)
    서블릿에서 PagingUtil.resolvePageSize()로 넣은 request 속성 "pageSize"를 사용
    변경 시 현재 URL의 다른 조건은 유지하고 size만 바꿔 1페이지로 이동
--%>
<%
    Object psAttr = request.getAttribute("pageSize");
    int psCurrent = psAttr instanceof Integer ? (Integer) psAttr : util.PagingUtil.DEFAULT_PAGE_SIZE;
%>
<select class="page-size-select" aria-label="페이지당 노출 개수">
    <% for (int psOpt : util.PagingUtil.PAGE_SIZE_OPTIONS) { %>
        <option value="<%= psOpt %>" <%= psOpt == psCurrent ? "selected" : "" %>><%= psOpt %>개씩 보기</option>
    <% } %>
</select>
<script>
    // 인라인 onchange 안에서는 URL이 document.URL(문자열)로 해석되므로 별도 스크립트로 처리
    document.querySelectorAll('.page-size-select').forEach(function (select) {
        select.addEventListener('change', function () {
            var url = new window.URL(window.location.href);
            url.searchParams.set('size', this.value);
            url.searchParams.set('page', '1');
            window.location.href = url.toString();
        });
    });
</script>
