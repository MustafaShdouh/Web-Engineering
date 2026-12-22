package edu.se432.lrs.web.admin.category;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceCategory;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.service.CategoryService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * GET  /admin/categories          table grouped by type + create form
 * POST /admin/categories          create (type, name)
 * POST /admin/categories/update   rename (id, name)
 * POST /admin/categories/delete   delete (id); its resources keep category NULL
 * SYS_ADMIN only (AuthorizationFilter guards /admin/**).
 */
@WebServlet({"/admin/categories", "/admin/categories/update", "/admin/categories/delete"})
public class CategoriesServlet extends HttpServlet {

    private CategoryService categories;

    @Override
    public void init() throws ServletException {
        categories = AppServices.from(getServletContext()).categories();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/admin/categories".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        render(req, resp, Map.of(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        try {
            if (path.endsWith("/update")) {
                categories.rename(intParam(req, "id"), req.getParameter("name"));
                Flash.success(req, "Category renamed.");
            } else if (path.endsWith("/delete")) {
                categories.delete(intParam(req, "id"));
                Flash.success(req, "Category deleted.");
            } else {
                categories.create(Forms.enumOrNull(req, "type", ResourceType.class), req.getParameter("name"));
                Flash.success(req, "Category created.");
            }
        } catch (ValidationException e) {
            if (path.endsWith("/update")) {           // inline rename: show the problem as a flash
                Flash.error(req, e.getMessage());
            } else {
                render(req, resp, e.getFieldErrors(), Forms.params(req));
                return;
            }
        }
        Views.redirect(req, resp, "/admin/categories");
    }

    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors,
                        Map<String, String> form) throws ServletException, IOException {
        Map<ResourceType, List<ResourceCategory>> byType = new EnumMap<>(ResourceType.class);
        for (ResourceType t : ResourceType.values()) {
            byType.put(t, new ArrayList<>());
        }
        for (ResourceCategory c : categories.list(null)) {
            byType.get(c.getResourceType()).add(c);
        }
        req.setAttribute("byType", byType);
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("errors", errors);
        req.setAttribute("form", form);
        Views.render(req, resp, "admin/categories");
    }

    private static int intParam(HttpServletRequest req, String name) {
        return Math.toIntExact(Forms.requireLong(req, name));
    }
}
