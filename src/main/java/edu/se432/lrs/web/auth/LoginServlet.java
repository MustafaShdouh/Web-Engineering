package edu.se432.lrs.web.auth;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.AuthenticationException;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.AuthService;
import edu.se432.lrs.web.filter.CsrfFilter;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private AuthService auth;

    @Override
    public void init() throws ServletException {
        auth = AppServices.from(getServletContext()).auth();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (Forms.currentUser(req) != null) {
            Views.redirect(req, resp, "/");
            return;
        }
        render(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            // The password is read raw: Forms would trim it.
            SessionUser me = auth.login(req.getParameter("email"), req.getParameter("password"));
            // New session id and token, so values known before the login are worthless (session fixation).
            req.changeSessionId();
            HttpSession session = req.getSession();
            session.setAttribute(CsrfFilter.SESSION_ATTRIBUTE, CsrfFilter.newToken());
            session.setAttribute("currentUser", me);
            Views.redirect(req, resp, Forms.safeNext(req.getParameter("next")));
        } catch (AuthenticationException e) {
            req.setAttribute("error", e.getMessage());
            render(req, resp);
        }
    }

    private static void render(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> form = Forms.params(req);
        form.remove("password");
        req.setAttribute("form", form);
        Views.render(req, resp, "auth/login");
    }
}
