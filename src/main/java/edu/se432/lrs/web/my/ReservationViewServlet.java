package edu.se432.lrs.web.my;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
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

/** GET /my/reservations/view?id= : one of my reservations with its history timeline. */
@WebServlet("/my/reservations/view")
public class ReservationViewServlet extends HttpServlet {

    private transient ReservationService reservations;

    @Override
    public void init() {
        reservations = AppServices.from(getServletContext()).reservations();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        Reservation r = reservations.getForUser(me, id);               // NotFound unless owner
        if (!AccessPolicy.ownsReservation(me, r)) {
            throw new NotFoundException("Reservation");
        }
        boolean canCancel = (r.getStatus() == ReservationStatus.PENDING || r.getStatus() == ReservationStatus.APPROVED)
                && LocalDateTime.now().isBefore(r.getStartAt());

        req.setAttribute("reservation", r);
        req.setAttribute("history", reservations.history(me, id));
        req.setAttribute("canCancel", canCancel);
        Views.render(req, resp, "my/reservation");
    }
}
