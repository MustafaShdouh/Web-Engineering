package edu.se432.lrs.web.manage.maintenance;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.MaintenanceService;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/manage/maintenance/new")
public class MaintenanceNewServlet extends HttpServlet {
    private ResourceService resources;
    private MaintenanceService maintenance;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        this.resources = app.resources();
        this.maintenance = app.maintenance();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long resourceId = Forms.requireLong(req, "resourceId");
        Map<String, String> params = Forms.params(req);
        boolean includePast = MaintenanceServlet.isTrue(params.get("includePast"));

        try {
            Map<String, String> errors = new LinkedHashMap<>();
            LocalDate startDate = parseDate(req, "startDate", errors);
            LocalTime startTime = parseTime(req, "startTime", errors);
            LocalDate endDate = parseDate(req, "endDate", errors);
            LocalTime endTime = parseTime(req, "endTime", errors);

            if (startDate == null) {
                errors.putIfAbsent("startDate", "Start date is required.");
            }
            if (startTime == null) {
                errors.putIfAbsent("startTime", "Start time is required.");
            }
            if (endDate == null) {
                errors.putIfAbsent("endDate", "End date is required.");
            }
            if (endTime == null) {
                errors.putIfAbsent("endTime", "End time is required.");
            }

            String reason = params.get("reason");
            String trimmedReason = (reason == null) ? "" : reason.trim();
            if (trimmedReason.length() < 3 || trimmedReason.length() > 255) {
                errors.putIfAbsent("reason", "Reason must be between 3 and 255 characters.");
            }

            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }

            LocalDateTime start = LocalDateTime.of(startDate, startTime);
            LocalDateTime end = LocalDateTime.of(endDate, endTime);
            maintenance.schedule(me, resourceId, start, end, reason);

            Flash.success(req, "Maintenance window scheduled.");
            String suffix = includePast ? "&includePast=true" : "";
            Views.redirect(req, resp, "/manage/maintenance?resourceId=" + resourceId + suffix);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", params);
            MaintenanceServlet.loadViewModel(req, me, resourceId, includePast, resources, maintenance);
            Views.render(req, resp, "manage/maintenance");
        } catch (ConflictException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("conflictCode", e.getCode());
            req.setAttribute("form", params);
            MaintenanceServlet.loadViewModel(req, me, resourceId, includePast, resources, maintenance);
            Views.render(req, resp, "manage/maintenance");
        }
    }

    private static LocalDate parseDate(HttpServletRequest req, String name, Map<String, String> errors) {
        try {
            return Forms.dateOrNull(req, name);
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
            return null;
        }
    }

    private static LocalTime parseTime(HttpServletRequest req, String name, Map<String, String> errors) {
        try {
            return Forms.timeOrNull(req, name);
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
            return null;
        }
    }
}