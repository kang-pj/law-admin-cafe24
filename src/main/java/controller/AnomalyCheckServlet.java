package controller;

import dao.IpListDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Admin;
import model.AnomalyTab;
import util.DBConnection;
import util.PagingUtil;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet(AnomalyTab.BASE_PATH + "/*")
public class AnomalyCheckServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        Admin admin = session == null ? null : (Admin) session.getAttribute("admin");
        if (admin == null) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return;
        }
        if (!admin.canViewAnomaly()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        AnomalyTab tab = AnomalyTab.forPathInfo(request.getPathInfo());
        if (tab == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("anomalyTab", tab);
        request.setAttribute("anomalyCompanyId", "ADMIN".equals(admin.getRole()) ? admin.getCompanyId() : null);
        if (tab.canReadIpList(admin)) {
            int size = PagingUtil.resolvePageSize(request, "anomaly." + tab.listType());
            try (Connection conn = DBConnection.getConnection()) {
                request.setAttribute("ipList", new IpListDAO(conn).getPage(admin, tab, PagingUtil.resolvePage(request), size));
            } catch (SQLException e) {
                // 저장소가 없는 환경은 조회 결과 0건과 분리해 안내한다.
                if (e.getErrorCode() != 1146 || !"42S02".equals(e.getSQLState())) {
                    log("이상체크 조회 실패 (SQLState=" + e.getSQLState() + ")");
                    response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "목록을 조회하지 못했습니다.");
                    return;
                }
            }
        }
        request.getRequestDispatcher("/WEB-INF/views/anomaly-check.jsp").forward(request, response);
    }
}
