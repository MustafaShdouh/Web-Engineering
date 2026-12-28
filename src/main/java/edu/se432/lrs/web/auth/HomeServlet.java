package edu.se432.lrs.web.auth;

import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET / : sends everyone to the first page of their role. The empty pattern matches only the root. */
@WebServlet("")
public class HomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Views.redirect(req, resp, homeOf(Forms.currentUser(req)));
    }

    private static String homeOf(SessionUser me) {
        if (me == null) {
            return "/login";
        }
        return switch (me.getRole()) {
            case STUDENT, FACULTY -> "/resources";
            case LAB_ADMIN -> "/manage/reservations";
            case SYS_ADMIN -> "/admin/users";
        };
    }
}
