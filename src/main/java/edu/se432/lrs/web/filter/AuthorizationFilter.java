package edu.se432.lrs.web.filter;

import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.web.util.Forms;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** 5th filter: which role may open which part of the site (A.9). The user is already authenticated. */
public class AuthorizationFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = Paths.of(req);
        if (Paths.isPublic(path)) {
            chain.doFilter(req, resp);
            return;
        }
        Role[] allowed = allowedRoles(path);
        if (allowed == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        SessionUser me = Forms.currentUser(req);
        if (me == null || !me.hasRole(allowed)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, resp);
    }

    /** null = no such area. */
    private static Role[] allowedRoles(String path) {
        if (under(path, "/my")) {
            return new Role[]{Role.STUDENT, Role.FACULTY};
        }
        if (under(path, "/manage")) {
            return new Role[]{Role.LAB_ADMIN, Role.SYS_ADMIN};
        }
        if (under(path, "/admin")) {
            return new Role[]{Role.SYS_ADMIN};
        }
        if (under(path, "/profile") || under(path, "/resources") || under(path, "/api") || path.equals("/logout")) {
            return Role.values();
        }
        return null;
    }

    /** "/my" covers "/my" and "/my/..." but not "/mystery". */
    private static boolean under(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }
}
