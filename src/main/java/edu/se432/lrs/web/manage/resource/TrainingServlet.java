package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * GET  /manage/resources/training?id=           authorized users + grant form
 * POST /manage/resources/training/grant         resourceId, email
 * POST /manage/resources/training/revoke        resourceId, userId
 * Only for scientific equipment that requires training; anything else is 404 (checked by the service).
 */
@WebServlet({"/manage/resources/training", "/manage/resources/training/grant", "/manage/resources/training/revoke"})
public class TrainingServlet extends HttpServlet {

    private AppServices app;

    @Override
    public void init() throws ServletException {
        app = AppServices.from(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/manage/resources/training".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        long id = Forms.requireLong(req, "id");
        render(req, resp, Forms.currentUser(req), id, Map.of(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long resourceId = Forms.requireLong(req, "resourceId");
        if (req.getServletPath().endsWith("/grant")) {
            try {
                boolean added = app.training().grant(me, resourceId, req.getParameter("email"));
                if (added) {
                    Flash.success(req, "Training authorization granted.");
                } else {
                    Flash.info(req, "This user is already authorized.");
                }
            } catch (ValidationException e) {
                render(req, resp, me, resourceId, e.getFieldErrors(), Forms.params(req));
                return;
            }
        } else if (req.getServletPath().endsWith("/revoke")) {
            app.training().revoke(me, resourceId, Forms.requireLong(req, "userId"));
            Flash.success(req, "Training authorization revoked.");
        } else {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        Views.redirect(req, resp, "/manage/resources/training?id=" + resourceId);
    }

    private void render(HttpServletRequest req, HttpServletResponse resp, SessionUser me, long id,
                        Map<String, String> errors, Map<String, String> form) throws ServletException, IOException {
        req.setAttribute("authorizations", app.training().list(me, id));   // 404 if not a training resource
        req.setAttribute("resource", app.resources().getById(id));
        req.setAttribute("errors", errors);
        req.setAttribute("form", form);
        Views.render(req, resp, "manage/training");
    }
}
