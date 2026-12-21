package edu.se432.lrs.web.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.service.TrainingService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalTime;
import java.util.Locale;

@WebServlet("/resources/view")
public class ResourceDetailServlet extends HttpServlet {
    private ResourceService resources;
    private TrainingService training;
    private SettingsService settings;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        this.resources = app.resources();
        this.training = app.training();
        this.settings = app.settings();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");

        Resource resource = resources.getForUser(me, id);
        boolean hasTraining = resource.isRequiresTraining()
                && training.isAuthorized(me.getId(), resource.getId());
        boolean canReserve = AccessPolicy.canReserve(me, resource, hasTraining);
        boolean canManage = AccessPolicy.canManageResource(me, resource);

        SystemSettings currentSettings = settings.get();
        LocalTime openTime = ReservationRules.openTime(resource, currentSettings);
        LocalTime closeTime = ReservationRules.closeTime(resource, currentSettings);

        String reserveBlockedReason = null;
        if (!canReserve && me.hasRole(Role.STUDENT, Role.FACULTY)) {
            if (resource.getStatus() != ResourceStatus.AVAILABLE) {
                reserveBlockedReason = "This resource is currently "
                        + resource.getStatus().getLabel().toLowerCase(Locale.ROOT)
                        + " and cannot be reserved.";
            } else if (resource.isRequiresTraining() && !hasTraining) {
                reserveBlockedReason = "Training authorization is required before reserving this resource.";
            }
        }

        req.setAttribute("resource", resource);
        req.setAttribute("canReserve", canReserve);
        req.setAttribute("canManage", canManage);
        req.setAttribute("openTime", openTime);
        req.setAttribute("closeTime", closeTime);
        req.setAttribute("reserveBlockedReason", reserveBlockedReason);

        Views.render(req, resp, "resources/detail");
    }
}