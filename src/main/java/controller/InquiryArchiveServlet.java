package controller;

import dao.InquiryHistoryDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import model.Admin;
import util.DBConnection;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@WebServlet("/admin/inquiry/archive")
public class InquiryArchiveServlet extends HttpServlet {
    static final String TOKEN_KEY = "inquiryArchiveToken";
    static final int MAX_BATCH = 2000;

    static String tokenFor(HttpSession session) {
        synchronized (session) {
            String token = (String) session.getAttribute(TOKEN_KEY);
            if (token == null) {
                token = UUID.randomUUID().toString();
                session.setAttribute(TOKEN_KEY, token);
            }
            return token;
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setHeader("Cache-Control", "no-store");
        HttpSession session = req.getSession(false);
        Admin actor = session == null ? null : (Admin) session.getAttribute("admin");
        if (actor == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String token = (String) session.getAttribute(TOKEN_KEY);
        if (!actor.canArchiveInquiries() || token == null || !token.equals(req.getHeader("X-CSRF-Token"))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Set<Long> ids = new LinkedHashSet<>();
        String value = req.getParameter("ids");
        try {
            if (value == null || value.length() > MAX_BATCH * 20) throw new NumberFormatException();
            String[] parts = value.split(",", -1);
            if (parts.length > MAX_BATCH) throw new NumberFormatException();
            for (String part : parts) {
                long id = Long.parseLong(part);
                if (id < 1) throw new NumberFormatException();
                ids.add(id);
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            InquiryHistoryDAO history = new InquiryHistoryDAO(conn);
            if (!history.isInstalled()) {
                resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                return;
            }
            resp.setStatus(history.archive(ids, actor) ? HttpServletResponse.SC_NO_CONTENT : HttpServletResponse.SC_CONFLICT);
        } catch (SQLException e) {
            // DB 오류 문구에는 신청 데이터가 포함될 수 있으므로 SQL 상태만 기록한다.
            log("신청 삭제 이력 기록 실패 (SQLState=" + e.getSQLState() + ")");
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
