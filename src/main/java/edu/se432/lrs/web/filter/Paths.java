package edu.se432.lrs.web.filter;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Set;

/** The path of a request as the filters see it, and which paths a guest may open. */
final class Paths {

    static final String STATIC_PREFIX = "/static/";

    private static final Set<String> PUBLIC = Set.of("/", "/login", "/register", "/api/departments");

    private Paths() {
    }

    /**
     * The decoded, normalised path inside the application. Never getRequestURI(): it is raw, so
     * "/admin;x/users" or "/%61dmin/users" would not look like "/admin/users".
     */
    static String of(HttpServletRequest req) {
        String info = req.getPathInfo();
        String path = req.getServletPath() + (info == null ? "" : info);
        return path.isEmpty() ? "/" : path;
    }

    static boolean isPublic(String path) {
        return PUBLIC.contains(path) || path.startsWith(STATIC_PREFIX);
    }
}
