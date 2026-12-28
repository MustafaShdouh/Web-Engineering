package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceStatus;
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

/** POST /manage/resources/status: Activate, Mark unavailable, Under maintenance, Deactivate. */
@WebServlet("/manage/resources/status")
public class ResourceStatusServlet extends HttpServlet {

    private ResourceService resources;

    @Override
    public void init() throws ServletException {
        resources = AppServices.from(getServletContext()).resources();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = Forms.requireLong(req, "id");
        ResourceStatus status = Forms.enumOrNull(req, "status", ResourceStatus.class);
        if (status == null) {
            throw new ValidationException("status", "Choose a status.");
        }
        resources.changeStatus(Forms.currentUser(req), id, status);
        Flash.success(req, "Status changed to " + status.getLabel() + ".");
        Views.redirect(req, resp, "/manage/resources");
    }
}
