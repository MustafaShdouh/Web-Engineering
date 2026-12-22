package edu.se432.lrs.web.util;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Rendering and redirect helpers shared by every servlet. JSPs live under /WEB-INF/views/. */
public final class Views {

    private Views() {
    }

    /** Forwards to /WEB-INF/views/&lt;view&gt;.jsp, e.g. render(req, resp, "manage/resources"). */
    public static void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    /** Redirects to an application path; the context path (/labres) is added here. */
    public static void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }
}
