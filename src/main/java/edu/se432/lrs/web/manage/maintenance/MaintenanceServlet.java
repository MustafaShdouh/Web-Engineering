package edu.se432.lrs.web.manage.maintenance;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.MaintenanceService;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/manage/maintenance")
public class MaintenanceServlet extends HttpServlet {
    private ResourceService resources;
    private MaintenanceService maintenance;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        this.resources = app.resources();
        this.maintenance = app.maintenance();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long resourceId = Forms.requireLong(req, "resourceId");
        boolean includePast = isTrue(req.getParameter("includePast"));

        loadViewModel(req, me, resourceId, includePast, resources, maintenance);
        if (req.getAttribute("form") == null) {
            req.setAttribute("form", Map.of());
        }
        Views.render(req, resp, "manage/maintenance");
    }

    static void loadViewModel(
            HttpServletRequest req,
            SessionUser me,
            long resourceId,
            boolean includePast,
            ResourceService resources,
            MaintenanceService maintenance
    ) {
        Resource resource = resources.getById(resourceId);
        if (!AccessPolicy.canManageResource(me, resource)) {
            throw new NotFoundException("Resource not found.");
        }
        List<MaintenanceWindow> windows = maintenance.listForResource(me, resourceId, includePast);
        req.setAttribute("resource", resource);
        req.setAttribute("windows", windows);
        req.setAttribute("includePast", includePast);
    }

    static boolean isTrue(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }
}