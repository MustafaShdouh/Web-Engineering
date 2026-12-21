package edu.se432.lrs.web.api;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.TimeSlot;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.service.AvailabilityService;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Json;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/slots")
public class SlotsApiServlet extends HttpServlet {
    private static final int DEFAULT_DAYS = 7;

    private AvailabilityService availability;
    private ResourceService resources;
    private SettingsService settings;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        this.availability = app.availability();
        this.resources = app.resources();
        this.settings = app.settings();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SessionUser me = Forms.currentUser(req);
            long resourceId = Forms.requireLong(req, "resourceId");
            LocalDate from = Forms.dateOrNull(req, "from");
            if (from == null) {
                from = LocalDate.now();
            }
            Integer daysParam = Forms.intOrNull(req, "days");
            int days = (daysParam == null) ? DEFAULT_DAYS : daysParam;

            List<TimeSlot> slots = availability.slots(me, resourceId, from, days);
            Resource resource = resources.getForUser(me, resourceId);
            SystemSettings currentSettings = settings.get();

            LocalTime open = ReservationRules.openTime(resource, currentSettings);
            LocalTime close = ReservationRules.closeTime(resource, currentSettings);
            LocalDate maxDate = LocalDate.now().plusDays(currentSettings.getMaxDaysAhead());

            List<Map<String, Object>> slotItems = new ArrayList<>(slots.size());
            for (TimeSlot slot : slots) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("start", slot.getStart());
                item.put("end", slot.getEnd());
                item.put("kind", slot.getKind());
                item.put("label", slot.getLabel());
                item.put("reservationId", slot.getReservationId());
                slotItems.add(item);
            }

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("open", open);
            body.put("close", close);
            body.put("from", from);
            body.put("days", days);
            body.put("maxDate", maxDate);
            body.put("slots", slotItems);
            Json.write(resp, HttpServletResponse.SC_OK, body);
        } catch (ValidationException e) {
            Json.error(resp, HttpServletResponse.SC_BAD_REQUEST, e.getCode(), firstError(e));
        } catch (ForbiddenException e) {
            Json.error(resp, HttpServletResponse.SC_FORBIDDEN, e.getCode(), e.getMessage());
        } catch (NotFoundException e) {
            Json.error(resp, HttpServletResponse.SC_NOT_FOUND, e.getCode(), e.getMessage());
        } catch (ConflictException e) {
            Json.error(resp, HttpServletResponse.SC_CONFLICT, e.getCode(), e.getMessage());
        } catch (AppException e) {
            getServletContext().log("Error in GET /api/slots", e);
            Json.error(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getCode(), "An unexpected error occurred.");
        } catch (Exception e) {
            getServletContext().log("Unexpected error in GET /api/slots", e);
            Json.error(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "ERROR", "An unexpected error occurred.");
        }
    }

    private static String firstError(ValidationException e) {
        Map<String, String> fieldErrors = e.getFieldErrors();
        if (fieldErrors != null && !fieldErrors.isEmpty()) {
            return fieldErrors.values().iterator().next();
        }
        return e.getMessage();
    }
}