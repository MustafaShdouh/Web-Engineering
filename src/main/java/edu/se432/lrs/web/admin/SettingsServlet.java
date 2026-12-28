package edu.se432.lrs.web.admin;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** GET and POST /admin/settings : the reservation limits and default hours used by every slice. */
@WebServlet("/admin/settings")
public class SettingsServlet extends HttpServlet {

    private SettingsService settings;

    @Override
    public void init() throws ServletException {
        settings = AppServices.from(getServletContext()).settings();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SystemSettings s = settings.get();
        Map<String, String> form = Map.of(
                "maxReservationMinutes", String.valueOf(s.getMaxReservationMinutes()),
                "maxDaysAhead", String.valueOf(s.getMaxDaysAhead()),
                "defaultOpenTime", s.getDefaultOpenTime().toString(),
                "defaultCloseTime", s.getDefaultCloseTime().toString());
        render(req, resp, form, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            settings.update(Forms.currentUser(req), bind(req));
            Flash.success(req, "Settings saved.");
            Views.redirect(req, resp, "/admin/settings");
        } catch (ValidationException e) {
            render(req, resp, Forms.params(req), e.getFieldErrors());
        }
    }

    /** Collects every missing or malformed field, so all of them are reported together. */
    private static SystemSettings bind(HttpServletRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        Integer minutes = read(errors, "maxReservationMinutes", () -> Forms.intOrNull(req, "maxReservationMinutes"));
        Integer days = read(errors, "maxDaysAhead", () -> Forms.intOrNull(req, "maxDaysAhead"));
        SystemSettings s = new SystemSettings();
        s.setDefaultOpenTime(read(errors, "defaultOpenTime", () -> Forms.timeOrNull(req, "defaultOpenTime")));
        s.setDefaultCloseTime(read(errors, "defaultCloseTime", () -> Forms.timeOrNull(req, "defaultCloseTime")));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        s.setMaxReservationMinutes(minutes);
        s.setMaxDaysAhead(days);
        return s;
    }

    private static <T> T read(Map<String, String> errors, String name, Supplier<T> reader) {
        try {
            T value = reader.get();
            if (value == null) {
                errors.put(name, "This value is required.");
            }
            return value;
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
            return null;
        }
    }

    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> form,
                        Map<String, String> errors) throws ServletException, IOException {
        req.setAttribute("settings", settings.get());
        req.setAttribute("form", form);
        req.setAttribute("errors", errors);
        Views.render(req, resp, "admin/settings");
    }
}
