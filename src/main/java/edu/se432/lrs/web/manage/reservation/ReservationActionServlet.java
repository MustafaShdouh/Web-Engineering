package edu.se432.lrs.web.manage.reservation;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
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

/** POST /manage/reservations/approve | reject | complete | cancel  (id, version, reason for reject and cancel). */
@WebServlet({"/manage/reservations/approve", "/manage/reservations/reject",
             "/manage/reservations/complete", "/manage/reservations/cancel"})
public class ReservationActionServlet extends HttpServlet {

    private transient ReservationService reservations;

    @Override
    public void init() {
        reservations = AppServices.from(getServletContext()).reservations();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        int version = (int) Forms.requireLong(req, "version");
        String reason = Forms.params(req).get("reason");
        String action = req.getServletPath().substring("/manage/reservations/".length());
        try {
            switch (action) {
                case "approve" -> {
                    reservations.approve(me, id, version);
                    Flash.success(req, "Reservation approved.");
                }
                case "reject" -> {
                    reservations.reject(me, id, version, reason);
                    Flash.success(req, "Reservation rejected.");
                }
                case "complete" -> {
                    reservations.complete(me, id, version);
                    Flash.success(req, "Reservation marked as completed.");
                }
                case "cancel" -> {
                    reservations.cancelByAdmin(me, id, version, reason);
                    Flash.success(req, "Reservation cancelled.");
                }
                default -> throw new IllegalStateException("Unmapped action " + action);
            }
        } catch (ValidationException e) {
            // Missing or too short reason: show the detail page again, keeping what was typed.
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", Forms.params(req));
            req.setAttribute("failedAction", action);
            ManageReservationViewServlet.loadModel(req, reservations, me, id);
            Views.render(req, resp, "manage/reservation");
            return;
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, "/manage/reservations/view?id=" + id);
    }
}
