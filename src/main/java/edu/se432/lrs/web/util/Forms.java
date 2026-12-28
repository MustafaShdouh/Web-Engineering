package edu.se432.lrs.web.util;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads request parameters. "OrNull" methods return null when the parameter is missing or blank and
 * throw ValidationException(name, message) when it is present but malformed.
 */
public final class Forms {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Forms() {
    }

    /** First value of each parameter, trimmed; blank parameters are left out. */
    public static Map<String, String> params(HttpServletRequest req) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String name : req.getParameterMap().keySet()) {
            String v = value(req, name);
            if (v != null) {
                out.put(name, v);
            }
        }
        return out;
    }

    /** The logged-in user; never null on protected paths, null for a guest on public ones. */
    public static SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute("currentUser");
    }

    public static long requireLong(HttpServletRequest req, String name) {
        Long v = longOrNull(req, name);
        if (v == null) {
            throw new ValidationException(name, "This value is required.");
        }
        return v;
    }

    public static Integer intOrNull(HttpServletRequest req, String name) {
        String v = value(req, name);
        try {
            return v == null ? null : Integer.valueOf(v);
        } catch (NumberFormatException e) {
            throw new ValidationException(name, "Enter a whole number.");
        }
    }

    public static Long longOrNull(HttpServletRequest req, String name) {
        String v = value(req, name);
        try {
            return v == null ? null : Long.valueOf(v);
        } catch (NumberFormatException e) {
            throw new ValidationException(name, "Enter a whole number.");
        }
    }

    /** yyyy-MM-dd. */
    public static LocalDate dateOrNull(HttpServletRequest req, String name) {
        String v = value(req, name);
        try {
            return v == null ? null : LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new ValidationException(name, "Enter a valid date.");
        }
    }

    /** HH:mm. */
    public static LocalTime timeOrNull(HttpServletRequest req, String name) {
        String v = value(req, name);
        try {
            return v == null ? null : LocalTime.parse(v, TIME);
        } catch (DateTimeParseException e) {
            throw new ValidationException(name, "Enter a valid time.");
        }
    }

    public static <E extends Enum<E>> E enumOrNull(HttpServletRequest req, String name, Class<E> type) {
        String v = value(req, name);
        try {
            return v == null ? null : Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(name, "Choose one of the listed values.");
        }
    }

    /** Page number of a list: at least 1; anything missing or malformed is page 1. */
    public static int page(HttpServletRequest req) {
        try {
            Integer p = intOrNull(req, "page");
            return p == null ? 1 : Math.max(1, p);
        } catch (ValidationException e) {
            return 1;
        }
    }

    /**
     * Where to go after login: a path of this application, or "/". Refuses "//host", "/\host" (browsers
     * read it as "//host") and control characters, so a link cannot send the user to another site.
     */
    public static String safeNext(String next) {
        if (next == null || !next.startsWith("/") || next.startsWith("//")
                || next.indexOf('\\') >= 0 || next.chars().anyMatch(ch -> ch < 0x20 || ch == 0x7f)) {
            return "/";
        }
        return next;
    }

    private static String value(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null || v.isBlank() ? null : v.trim();
    }
}
