package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.storage.ImageStorage;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** What the new and edit resource forms need, shared by both servlets. */
final class ResourceFormModel {

    private ResourceFormModel() {
    }

    /**
     * Request attributes for manage/resource-form: type, departments (only the managed one for a
     * LAB_ADMIN, all for SYS_ADMIN) and the categories of that type.
     */
    static void load(HttpServletRequest req, AppServices app, SessionUser me, ResourceType type) {
        Integer scope = AccessPolicy.managedScope(me);
        List<Department> departments = app.orgs().listDepartments(null).stream()
                .filter(d -> scope == null || d.getId() == scope)
                .toList();
        req.setAttribute("type", type);
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("departments", departments);
        req.setAttribute("categories", type == null ? List.of() : app.categories().list(type));
    }

    /**
     * The uploaded image part, or null when no file was chosen. When the upload is over the
     * multipart limits Tomcat throws IllegalStateException; that becomes {@link TooLargeException}
     * so the servlet can show the field error instead of a 500 page.
     */
    static Part imagePart(HttpServletRequest req) throws IOException, ServletException {
        try {
            Part p = req.getPart("image");
            return p == null || p.getSize() == 0 ? null : p;
        } catch (IllegalStateException e) {
            throw new TooLargeException();
        }
    }

    /**
     * A parameter read straight from the query string. After an oversize multipart upload Tomcat
     * refuses to parse the request parameters at all, so the form action carries ?type= or ?id=
     * in the URL and we read it from there.
     */
    static String queryParam(HttpServletRequest req, String name) {
        String qs = req.getQueryString();
        if (qs == null) {
            return null;
        }
        for (String pair : qs.split("&")) {
            int eq = pair.indexOf('=');
            String key = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
            if (key.equals(name)) {
                return eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /** Signals an upload over the 5 MB limit (message: {@link ImageStorage#TOO_LARGE}). */
    static final class TooLargeException extends RuntimeException {
        TooLargeException() {
            super(ImageStorage.TOO_LARGE);
        }
    }
}
