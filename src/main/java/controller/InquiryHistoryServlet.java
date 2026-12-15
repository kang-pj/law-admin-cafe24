package controller;

import dao.InquiryHistoryDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Admin;
import util.DBConnection;
import util.PagingUtil;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet("/admin/inquiry/history")
public class InquiryHistoryServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        Admin viewer = session == null ? null : (Admin) session.getAttribute("admin");
        if (viewer == null) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return;
        }
        if (!viewer.canArchiveInquiries()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            InquiryHistoryDAO dao = new InquiryHistoryDAO(conn);
            if (dao.isInstalled()) {
                int size = PagingUtil.resolvePageSize(request, "inquiryHistory");
                request.setAttribute("history", dao.getHistoryPage(viewer, PagingUtil.resolvePage(request), size));
            }
        } catch (SQLException e) {
            log("삭제 이력 조회 실패 (SQLState=" + e.getSQLState() + ")");
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "삭제 이력을 조회하지 못했습니다.");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/inquiry-history.jsp").forward(request, response);
    }
}
