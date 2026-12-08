package edu.se432.lrs.web.manage.reservation;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Reservation;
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

/** GET /manage/reservations/view?id= : details, requester contact, week calendar, history and actions. */
@WebServlet("/manage/reservations/view")
public class ManageReservationViewServlet extends HttpServlet {

    private transient ReservationService reservations;

    @Override
    public void init() {
        reservations = AppServices.from(getServletContext()).reservations();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        loadModel(req, reservations, me, id);
        Views.render(req, resp, "manage/reservation");
    }

    /** Shared with the action servlet, which re-renders this page when a reason is missing. */
    static void loadModel(HttpServletRequest req, ReservationService reservations, SessionUser me, long id) {
        Reservation r = reservations.getForUser(me, id);                // NotFound outside the manager's scope
        req.setAttribute("reservation", r);
        req.setAttribute("history", reservations.history(me, id));
        req.setAttribute("actions", ReservationActions.allowed(r));
        req.setAttribute("weekStart", r.getStartAt().toLocalDate()
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)));
    }
}
