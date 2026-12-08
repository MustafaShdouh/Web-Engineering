package edu.se432.lrs.web.my;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;

/** GET /my/reservations?tab=upcoming|history&status=&page= (STUDENT, FACULTY). */
@WebServlet("/my/reservations")
public class MyReservationsServlet extends HttpServlet {

    private transient ReservationService reservations;

    @Override
    public void init() {
        reservations = AppServices.from(getServletContext()).reservations();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        boolean history = "history".equals(req.getParameter("tab"));

        ReservationFilter f = new ReservationFilter();
        f.setPage(Forms.page(req));
        if (history) {
            f.setPastOnly(true);
            f.setStatus(Forms.enumOrNull(req, "status", ReservationStatus.class));
        } else {
            f.setUpcomingOnly(true);
        }
        Page<Reservation> page = reservations.listMine(me, f);

        Reservation featured = null;
        if (!history && page.getPage() == 1 && !page.getItems().isEmpty()) {
            featured = page.getItems().get(0);                 // the soonest upcoming reservation
        }

        req.setAttribute("tab", history ? "history" : "upcoming");
        req.setAttribute("page", page);
        req.setAttribute("featured", featured);
        req.setAttribute("now", LocalDateTime.now());              // Cancel is offered only before the start
        req.setAttribute("statuses", ReservationStatus.values());
        req.setAttribute("selectedStatus", f.getStatus() == null ? "" : f.getStatus().name());
        Views.render(req, resp, "my/reservations");
    }
}
