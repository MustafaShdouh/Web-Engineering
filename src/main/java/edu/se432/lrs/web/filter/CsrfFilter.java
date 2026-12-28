package edu.se432.lrs.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;

/**
 * 6th filter: every POST must carry the secret token of the session in the parameter _csrf. Another
 * site can make the browser send our cookie, but it cannot read the token out of our pages.
 */
public class CsrfFilter extends HttpFilter {

    public static final String SESSION_ATTRIBUTE = "csrfToken";
    public static final String PARAMETER = "_csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    /** The two image upload forms of S2; the only servlets with @MultipartConfig. */
    private static final Set<String> UPLOAD_PATHS = Set.of("/manage/resources/new", "/manage/resources/edit");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = Paths.of(req);
        if (path.startsWith(Paths.STATIC_PREFIX)) {        // files need no session
            chain.doFilter(req, resp);
            return;
        }
        HttpSession session = req.getSession();
        if (session.getAttribute(SESSION_ATTRIBUTE) == null) {
            session.setAttribute(SESSION_ATTRIBUTE, newToken());
        }
        if ("POST".equals(req.getMethod())
                && !matches((String) session.getAttribute(SESSION_ATTRIBUTE), token(req))
                && !isOversizeUpload(req, path)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, resp);
    }

    /** 32 random bytes, Base64URL. Also called at login, which starts a new token. */
    public static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String token(HttpServletRequest req) {
        try {
            return req.getParameter(PARAMETER);
        } catch (IllegalStateException e) {                // the container could not read the body
            return null;
        }
    }

    /** MessageDigest.isEqual takes the same time wherever the first difference is. */
    private static boolean matches(String expected, String actual) {
        return actual != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * When an upload is over the 5 MB limit Tomcat refuses to read the whole body, token included. The
     * request is let through only so that S2 can answer "too large": its servlets call getPart first,
     * which throws again, so they show the form with the error and never save anything. For any other
     * servlet getParts would also throw, which is why this is limited to the upload paths.
     */
    private static boolean isOversizeUpload(HttpServletRequest req, String path) throws IOException, ServletException {
        String type = req.getContentType();
        if (!UPLOAD_PATHS.contains(path) || type == null || !type.toLowerCase(Locale.ROOT).startsWith("multipart/form-data")) {
            return false;
        }
        try {
            req.getParts();
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }
}
