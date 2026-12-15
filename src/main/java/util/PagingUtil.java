package util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 게시판 리스트 페이징 파라미터 처리
 */
public class PagingUtil {

    /** 선택 가능한 페이지당 노출 개수 */
    public static final int[] PAGE_SIZE_OPTIONS = {10, 30, 50, 100};
    public static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 페이지당 노출 개수를 결정한다.
     * - size 파라미터가 허용값이면 사용하고 세션에 기억한다 (리스트별로 따로 기억).
     * - 파라미터가 없으면 세션에 기억된 값, 그것도 없으면 기본값 10.
     * 결과는 request 속성 "pageSize"로도 넣어 JSP에서 사용한다.
     */
    public static int resolvePageSize(HttpServletRequest request, String listKey) {
        String sessionKey = "pageSize." + listKey;
        HttpSession session = request.getSession();
        int size = DEFAULT_PAGE_SIZE;

        Integer requested = parseAllowed(request.getParameter("size"));
        if (requested != null) {
            size = requested;
            session.setAttribute(sessionKey, size);
        } else if (session.getAttribute(sessionKey) instanceof Integer) {
            size = (Integer) session.getAttribute(sessionKey);
        }

        request.setAttribute("pageSize", size);
        return size;
    }

    /** page 파라미터 파싱 (숫자가 아니거나 1 미만이면 1) */
    public static int resolvePage(HttpServletRequest request) {
        try {
            int page = Integer.parseInt(request.getParameter("page"));
            return Math.max(page, 1);
        } catch (Exception e) {
            return 1;
        }
    }

    private static Integer parseAllowed(String value) {
        if (value == null) return null;
        try {
            int v = Integer.parseInt(value.trim());
            for (int option : PAGE_SIZE_OPTIONS) {
                if (option == v) return v;
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}
