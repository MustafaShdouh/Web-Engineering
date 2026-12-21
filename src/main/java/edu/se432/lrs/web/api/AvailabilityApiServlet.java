package edu.se432.lrs.web.api;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.AvailabilityService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Json;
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

@WebServlet("/api/availability")
public class AvailabilityApiServlet extends HttpServlet {
    private AvailabilityService availability;

    @Override
    public void init() throws ServletException {
        this.availability = AppServices.from(getServletContext()).availability();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SessionUser me = Forms.currentUser(req);
            long resourceId = Forms.requireLong(req, "resourceId");
            LocalDate date = Forms.dateOrNull(req, "date");
            LocalTime start = Forms.timeOrNull(req, "start");
            LocalTime end = Forms.timeOrNull(req, "end");

            Map<String, String> errors = new LinkedHashMap<>();
            if (date == null) {
                errors.put("date", "Date is required.");
            }
            if (start == null) {
                errors.put("start", "Start time is required.");
            }
            if (end == null) {
                errors.put("end", "End time is required.");
            }
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }

            AvailabilityResult result = availability.check(
                    me,
                    resourceId,
                    LocalDateTime.of(date, start),
                    LocalDateTime.of(date, end)
            );

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("available", result.isAvailable());
            body.put("verdict", result.getVerdict());
            body.put("message", result.getMessage());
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
            getServletContext().log("Error in GET /api/availability", e);
            Json.error(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getCode(), "An unexpected error occurred.");
        } catch (Exception e) {
            getServletContext().log("Unexpected error in GET /api/availability", e);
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