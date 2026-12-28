package edu.se432.lrs.web.manage.reservation;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.service.ResourceService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GET /manage/reservations?status=&resourceId=&from=&to=&q=&page= (LAB_ADMIN, SYS_ADMIN).
 * status defaults to PENDING; status=ALL removes the filter. Scope comes from AccessPolicy.managedScope.
 */
@WebServlet("/manage/reservations")
public class ManageReservationsServlet extends HttpServlet {

    private transient ReservationService reservations;
    private transient ResourceService resources;

    @Override
    public void init() {
        AppServices app = AppServices.from(getServletContext());
        reservations = app.reservations();
        resources = app.resources();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        Map<String, String> form = Forms.params(req);

        String statusParam = form.getOrDefault("status", ReservationStatus.PENDING.name());
        ReservationFilter f = new ReservationFilter();
        f.setPage(Forms.page(req));
        try {
            f.setStatus("ALL".equals(statusParam) ? null : ReservationStatus.valueOf(statusParam));
            f.setResourceId(Forms.longOrNull(req, "resourceId"));
            f.setFrom(filterDate(req, "from"));
            f.setTo(filterDate(req, "to"));
            f.setQ(form.get("q"));
        } catch (IllegalArgumentException | ValidationException e) {
            // A hand-edited query string: show the default list with a message instead of failing.
            req.setAttribute("error", "Some filters were not valid and were ignored.");
            f = new ReservationFilter();
            f.setStatus(ReservationStatus.PENDING);
            statusParam = ReservationStatus.PENDING.name();
            form = Map.of();                                   // do not echo the bad values back
        }
        Page<Reservation> page = reservations.listManaged(me, f);

        req.setAttribute("page", page);
        req.setAttribute("form", form);
        req.setAttribute("selectedResourceId", f.getResourceId());
        req.setAttribute("now", LocalDateTime.now());              // inline Approve only before the start
        req.setAttribute("selectedStatus", statusParam);
        req.setAttribute("statuses", ReservationStatus.values());
        req.setAttribute("scopeResources", resourcesInScope(me));
        req.setAttribute("pagerBase", pagerBase(statusParam, f));
        Views.render(req, resp, "manage/reservations");
    }

    /** A filter date. Years outside 1 to 9999 parse in Java but are too large for the database, so they are refused. */
    private static LocalDate filterDate(HttpServletRequest req, String name) {
        LocalDate date = Forms.dateOrNull(req, name);
        if (date != null && (date.getYear() < 1 || date.getYear() > 9999)) {
            throw new ValidationException(name, "Enter a valid date.");
        }
        return date;
    }

    /** Every resource the actor manages, for the resource select (ResourceService pages by 20, so read all pages). */
    private List<Resource> resourcesInScope(SessionUser me) {
        List<Resource> all = new ArrayList<>();
        int p = 1;
        Page<Resource> page;
        do {
            page = resources.listManaged(me, null, null, null, p++);
            all.addAll(page.getItems());
        } while (page.isHasNext());
        return all;
    }

    /** Base URL for the pager, keeping the current filters. */
    private static String pagerBase(String status, ReservationFilter f) {
        StringBuilder sb = new StringBuilder("/manage/reservations?status=").append(enc(status));
        if (f.getResourceId() != null) {
            sb.append("&resourceId=").append(f.getResourceId());
        }
        if (f.getFrom() != null) {
            sb.append("&from=").append(f.getFrom());
        }
        if (f.getTo() != null) {
            sb.append("&to=").append(f.getTo());
        }
        if (f.getQ() != null) {
            sb.append("&q=").append(enc(f.getQ()));
        }
        return sb.toString();
    }

    private static String enc(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }
}
