package edu.se432.lrs.web.my;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** POST /my/reservations/cancel (id): the owner cancels before the start time. */
@WebServlet("/my/reservations/cancel")
public class CancelReservationServlet extends HttpServlet {

    private transient ReservationService reservations;

    @Override
    public void init() {
        reservations = AppServices.from(getServletContext()).reservations();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        try {
            reservations.cancelByUser(me, id);
            Flash.success(req, "Reservation cancelled.");
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, "/my/reservations/view?id=" + id);
    }
}
