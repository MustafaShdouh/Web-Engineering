package edu.se432.lrs.web.util;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

public final class Json {
    private Json() {

    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '/' && i > 0 && s.charAt(i - 1) == '<') {
                sb.append("\\/");
            } else if (c == '\b') {
                sb.append("\\b");
            } else if (c == '\f') {
                sb.append("\\f");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < 0x20) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }

        }
        return sb.toString();
    }

    private static String toJson(Object value) {
        if (value == null)
            return "null";
        if (value instanceof String s)
            return "\"" + escape(s) + "\"";
        if (value instanceof Number n) {
            double d = n.doubleValue();
            return (Double.isNaN(d) || Double.isInfinite(d)) ? "null" : n.toString();
        }
        if (value instanceof Boolean b)
            return b.toString();
        if (value instanceof Enum<?> e)
            return "\"" + escape(e.name()) + "\"";
        if (value instanceof LocalDate d)
            return "\"" + d.format(DateTimeFormatter.ISO_LOCAL_DATE) + "\"";
        if (value instanceof LocalTime t)
            return "\"" + t.format(DateTimeFormatter.ofPattern("HH:mm")) + "\"";
        if (value instanceof LocalDateTime dt)
            return "\"" + dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")) + "\"";
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first)
                    sb.append(',');
                first = false;
                sb.append('"').append(escape(String.valueOf(entry.getKey()))).append("\":")
                        .append(toJson(entry.getValue()));
            }
            return sb.append('}').toString();
        }
        if (value instanceof Iterable<?> list) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : list) {
                if (!first)
                    sb.append(',');
                first = false;
                sb.append(toJson(item));
            }
            return sb.append(']').toString();
        }
        throw new IllegalArgumentException("Unsupported JSON type: " + value.getClass().getName());

    }

    public static void write(HttpServletResponse resp, int status, Object value) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json; charset=UTF-8");
        resp.getWriter().write(toJson(value));
    }

    public static void error(HttpServletResponse resp, int status, String code, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("code", code);
        body.put("message", message);
        write(resp, status, body);
    }
}
