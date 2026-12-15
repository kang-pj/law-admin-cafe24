package util;

import jakarta.servlet.*;
import java.io.IOException;

public class EncodingFilter implements Filter {
    private String encoding;
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        encoding = filterConfig.getInitParameter("encoding");
        if (encoding == null) {
            encoding = "UTF-8";
        }
    }
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, 
                        FilterChain chain) throws IOException, ServletException {
        request.setCharacterEncoding(encoding);
        response.setCharacterEncoding(encoding);
        response.setContentType("text/html; charset=" + encoding);
        if (dao.LocalInquiryArchive.enabled()) {
            var req = (jakarta.servlet.http.HttpServletRequest) request;
            var res = (jakarta.servlet.http.HttpServletResponse) response;
            res.setHeader("Cache-Control", "no-store");
            res.setHeader("X-Local-Preview", "local-archive");
            request.setAttribute("localArchivePreview", true);
            String path = req.getServletPath();
            String method = req.getMethod();
            boolean permittedPost = "POST".equals(method) && ("/admin/login".equals(path) || "/admin/inquiry/archive".equals(path));
            if ((!"GET".equals(method) && !"HEAD".equals(method) && !permittedPost)
                    || "/analyze-tables.jsp".equals(path) || "/check-ip.jsp".equals(path)) {
                res.setStatus(403);
                res.getWriter().print("로컬 미리보기에서는 운영 데이터를 변경할 수 없습니다.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
    
    @Override
    public void destroy() {
    }
}
