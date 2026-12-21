package edu.se432.lrs.web.manage.maintenance;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.MaintenanceService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/manage/maintenance/cancel")
public class MaintenanceCancelServlet extends HttpServlet {
    private MaintenanceService maintenance;

    @Override
    public void init() throws ServletException {
        this.maintenance = AppServices.from(getServletContext()).maintenance();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        Long resourceId = Forms.longOrNull(req, "resourceId");
        boolean includePast = MaintenanceServlet.isTrue(req.getParameter("includePast"));

        String target = (resourceId != null)
                ? "/manage/maintenance?resourceId=" + resourceId + (includePast ? "&includePast=true" : "")
                : "/manage/resources";

        try {
            maintenance.cancel(me, id);
            Flash.success(req, "Maintenance window cancelled.");
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }

        Views.redirect(req, resp, target);
    }
}