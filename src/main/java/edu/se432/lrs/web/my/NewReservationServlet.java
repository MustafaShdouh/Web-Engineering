package edu.se432.lrs.web.my;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.service.TrainingService;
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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** GET/POST /my/reservations/new?resourceId= : the reservation request form (STUDENT, FACULTY). */
@WebServlet("/my/reservations/new")
public class NewReservationServlet extends HttpServlet {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private transient ReservationService reservations;
    private transient ResourceService resources;
    private transient TrainingService training;
    private transient SettingsService settings;

    @Override
    public void init() {
        AppServices app = AppServices.from(getServletContext());
        reservations = app.reservations();
        resources = app.resources();
        training = app.training();
        settings = app.settings();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long resourceId = Forms.requireLong(req, "resourceId");
        loadFormModel(req, me, resourceId);
        req.setAttribute("form", Map.of("resourceId", String.valueOf(resourceId)));
        Views.render(req, resp, "my/reservation-form");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long resourceId = Forms.requireLong(req, "resourceId");
        try {
            ReservationRequest r = readRequest(req, resourceId);
            Reservation created = reservations.create(me, r);
            Flash.success(req, "Reservation submitted. Status: Pending Approval.");
            Views.redirect(req, resp, "/my/reservations/view?id=" + created.getId());
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", Forms.params(req));
            loadFormModel(req, me, resourceId);
            Views.render(req, resp, "my/reservation-form");
        } catch (ConflictException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", Forms.params(req));
            loadFormModel(req, me, resourceId);
            Views.render(req, resp, "my/reservation-form");
        }
        // NotFoundException, ForbiddenException, DataAccessException propagate (ErrorFilter / 500 page).
    }

    /** Reads the form; every badly formatted field is reported at once, not only the first one. */
    private static ReservationRequest readRequest(HttpServletRequest req, long resourceId) {
        Map<String, String> errors = new LinkedHashMap<>();
        ReservationRequest r = new ReservationRequest();
        r.setResourceId(resourceId);
        r.setDate(read(errors, () -> Forms.dateOrNull(req, "date")));
        r.setStartTime(read(errors, () -> Forms.timeOrNull(req, "startTime")));
        r.setEndTime(read(errors, () -> Forms.timeOrNull(req, "endTime")));
        r.setPurposeType(read(errors, () -> Forms.enumOrNull(req, "purposeType", PurposeType.class)));
        r.setPurpose(Forms.params(req).get("purpose"));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return r;
    }

    private static <T> T read(Map<String, String> errors, Supplier<T> parse) {
        try {
            return parse.get();
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
            return null;
        }
    }

    /** Resource summary, whether (and why not) it can be reserved, time and purpose options. */
    private void loadFormModel(HttpServletRequest req, SessionUser me, long resourceId) {
        Resource resource = resources.getForUser(me, resourceId);          // NotFound if the user cannot see it
        SystemSettings s = settings.get();
        boolean trained = training.isAuthorized(me.getId(), resourceId);
        boolean canReserve = AccessPolicy.canReserve(me, resource, trained);

        LocalTime open = ReservationRules.openTime(resource, s);
        LocalTime close = ReservationRules.closeTime(resource, s);
        List<String> startTimes = new ArrayList<>();
        List<String> endTimes = new ArrayList<>();
        // Counted in minutes of the day so the loop can never wrap past midnight.
        int first = open.toSecondOfDay() / 60;
        int last = close.toSecondOfDay() / 60;
        for (int m = first; m <= last; m += 15) {
            String hhmm = LocalTime.ofSecondOfDay(m * 60L).format(HH_MM);
            if (m < last) {
                startTimes.add(hhmm);
            }
            if (m > first) {
                endTimes.add(hhmm);
            }
        }

        req.setAttribute("resource", resource);
        req.setAttribute("openTime", open);
        req.setAttribute("closeTime", close);
        req.setAttribute("canReserve", canReserve);
        req.setAttribute("cannotReserveReason", canReserve ? null : reason(me, resource, trained));
        req.setAttribute("startTimes", startTimes);
        req.setAttribute("endTimes", endTimes);
        req.setAttribute("purposeTypes", me.getRole() == Role.FACULTY
                ? List.of(PurposeType.RESEARCH, PurposeType.TEACHING)
                : List.of(PurposeType.COURSEWORK, PurposeType.RESEARCH));
        req.setAttribute("maxDate", LocalDate.now().plusDays(s.getMaxDaysAhead()));
    }

    private static String reason(SessionUser me, Resource r, boolean trained) {
        if (!me.hasRole(Role.STUDENT, Role.FACULTY)) {
            return "Administrators cannot make reservations.";
        }
        if (r.getStatus() != ResourceStatus.AVAILABLE) {
            return "This resource is not currently available (" + r.getStatus().getLabel() + ").";
        }
        if (r.isRequiresTraining() && !trained) {
            return "This equipment requires a training authorization. Ask the laboratory administrator.";
        }
        return "You cannot reserve this resource.";
    }
}
