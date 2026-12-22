package edu.se432.lrs.web.util;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

/**
 * A one-time message shown after a redirect (Post/Redirect/Get). The servlet stores it in the
 * session under "flash"; page.tag prints it once and removes it.
 */
public final class Flash implements Serializable {

    public static final String ATTRIBUTE = "flash";

    private final String type;
    private final String message;

    private Flash(String type, String message) {
        this.type = type;
        this.message = message;
    }

    public static void success(HttpServletRequest req, String message) {
        put(req, "success", message);
    }

    public static void error(HttpServletRequest req, String message) {
        put(req, "error", message);
    }

    public static void info(HttpServletRequest req, String message) {
        put(req, "info", message);
    }

    private static void put(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute(ATTRIBUTE, new Flash(type, message));
    }

    /** "success", "error" or "info"; also the suffix of the CSS class alert-*. */
    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
