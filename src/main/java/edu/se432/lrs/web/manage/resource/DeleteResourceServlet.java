package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** POST /manage/resources/delete: refused while the resource has upcoming reservations. */
@WebServlet("/manage/resources/delete")
public class DeleteResourceServlet extends HttpServlet {

    private ResourceService resources;

    @Override
    public void init() throws ServletException {
        resources = AppServices.from(getServletContext()).resources();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            resources.delete(Forms.currentUser(req), Forms.requireLong(req, "id"));
            Flash.success(req, "Resource deleted.");
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, "/manage/resources");
    }
}
