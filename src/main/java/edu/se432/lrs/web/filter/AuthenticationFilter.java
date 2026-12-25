package edu.se432.lrs.web.filter;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.AuthService;
import edu.se432.lrs.service.UserService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 4th filter: everything except the public paths needs a logged-in, still active user. It also refreshes
 * currentUser from the database, so the filters and servlets after it never work with an old role.
 * It does not care about roles; that is AuthorizationFilter's job.
 */
public class AuthenticationFilter extends HttpFilter {

    private AuthService auth;
    private UserService users;

    /** Used by the container; init() then finds the services. */
    public AuthenticationFilter() {
    }

    AuthenticationFilter(AuthService auth, UserService users) {
        this.auth = auth;
        this.users = users;
    }

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        auth = app.auth();
        users = app.users();
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if (Paths.isPublic(Paths.of(req))) {
            chain.doFilter(req, resp);
            return;
        }
        SessionUser me = Forms.currentUser(req);
        if (me == null) {
            Views.redirect(req, resp, loginPath(req));
            return;
        }
        // Asked on every request, so blocking or deleting a user takes effect at once.
        if (!auth.isActive(me.getId())) {
            req.getSession().invalidate();
            Flash.error(req, "Your account is not active.");
            Views.redirect(req, resp, "/login");
            return;
        }
        // A changed role or managed department also takes effect at once, without a new login.
        req.getSession().setAttribute("currentUser", SessionUser.from(users.getById(me.getId())));
        chain.doFilter(req, resp);
    }

    /** After login the user returns to the page they asked for. A POST cannot be repeated, so it gets no next. */
    private static String loginPath(HttpServletRequest req) {
        if (!"GET".equals(req.getMethod())) {
            return "/login";
        }
        String query = req.getQueryString();
        String target = Paths.of(req) + (query == null ? "" : "?" + query);
        return "/login?next=" + URLEncoder.encode(target, StandardCharsets.UTF_8);
    }
}
