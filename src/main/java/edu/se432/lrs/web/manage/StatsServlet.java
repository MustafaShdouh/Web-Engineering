package edu.se432.lrs.web.manage;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.StatisticsService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /manage/stats?from=&to=: reservation statistics and utilization. Default: 1st of this month to today. */
@WebServlet("/manage/stats")
public class StatsServlet extends HttpServlet {

    private StatisticsService statistics;

    @Override
    public void init() throws ServletException {
        statistics = AppServices.from(getServletContext()).statistics();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        Map<String, String> form = new LinkedHashMap<>(Forms.params(req));
        try {
            LocalDate today = LocalDate.now();
            LocalDate from = orDefault(Forms.dateOrNull(req, "from"), today.withDayOfMonth(1));
            LocalDate to = orDefault(Forms.dateOrNull(req, "to"), today);
            form.put("from", from.toString());
            form.put("to", to.toString());
            ReservationStats stats = statistics.reservationStats(me, from, to);
            req.setAttribute("stats", stats);
            req.setAttribute("pendingCount", stats.getCountsByStatus().get(ReservationStatus.PENDING));
            req.setAttribute("rows", statistics.utilization(me, from, to));
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("rows", List.of());
        }
        req.setAttribute("form", form);
        req.setAttribute("statuses", ReservationStatus.values());
        Views.render(req, resp, "manage/stats");
    }

    private static LocalDate orDefault(LocalDate value, LocalDate fallback) {
        return value == null ? fallback : value;
    }
}
