package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET /manage/resources/history?id=: every reservation of one resource, newest first (data from S4). */
@WebServlet("/manage/resources/history")
public class ResourceHistoryServlet extends HttpServlet {

    private AppServices app;

    @Override
    public void init() throws ServletException {
        app = AppServices.from(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        Resource r = app.resources().getById(id);
        if (!AccessPolicy.canManageResource(me, r)) {
            throw new NotFoundException("Resource");
        }
        req.setAttribute("resource", r);
        req.setAttribute("page", app.reservations().listForResource(me, id, Forms.page(req)));
        req.setAttribute("pagerBase", "/manage/resources/history?id=" + id);
        Views.render(req, resp, "manage/resource-history");
    }
}
