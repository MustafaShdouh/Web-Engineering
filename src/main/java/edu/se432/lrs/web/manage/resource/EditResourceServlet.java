package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.factory.ResourceFactoryProvider;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.storage.ImageStorage;
import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.Map;

/** GET/POST /manage/resources/edit?id=: the same form pre-filled; the type cannot change. */
@WebServlet("/manage/resources/edit")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class EditResourceServlet extends HttpServlet {

    private AppServices app;

    @Override
    public void init() throws ServletException {
        app = AppServices.from(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        Resource r = managed(me, Forms.requireLong(req, "id"));
        ResourceFormModel.load(req, app, me, r.getType());
        req.setAttribute("resource", r);
        req.setAttribute("form", ResourceFactoryProvider.forType(r.getType()).toForm(r));
        Views.render(req, resp, "manage/resource-form");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = idFromQuery(req);                         // from the URL: survives a failed upload
        try {
            Part image = ResourceFormModel.imagePart(req);
            Resource r = app.resources().update(me, id, Forms.params(req), image);
            Flash.success(req, "Resource \"" + r.getName() + "\" saved.");
            Views.redirect(req, resp, "/manage/resources");
        } catch (ResourceFormModel.TooLargeException e) {
            reRender(req, resp, me, id, Map.of("image", ImageStorage.TOO_LARGE), null);
        } catch (ValidationException e) {
            reRender(req, resp, me, id, e.getFieldErrors(), null);
        } catch (ConflictException e) {
            reRender(req, resp, me, id, Map.of(), e.getMessage());
        }
    }

    private void reRender(HttpServletRequest req, HttpServletResponse resp, SessionUser me, long id,
                          Map<String, String> errors, String error) throws ServletException, IOException {
        Resource r = managed(me, id);
        Map<String, String> form;
        try {
            form = Forms.params(req);
        } catch (IllegalStateException e) {
            form = Map.of();
        }
        if (form.isEmpty()) {                               // body unreadable after an oversize upload
            form = ResourceFactoryProvider.forType(r.getType()).toForm(r);
        }
        ResourceFormModel.load(req, app, me, r.getType());
        req.setAttribute("resource", r);
        req.setAttribute("errors", errors);
        req.setAttribute("error", error);
        req.setAttribute("form", form);
        Views.render(req, resp, "manage/resource-form");
    }

    private static long idFromQuery(HttpServletRequest req) {
        try {
            return Long.parseLong(ResourceFormModel.queryParam(req, "id"));
        } catch (NumberFormatException e) {          // also covers a missing id (null)
            throw new ValidationException("id", "Invalid id.");
        }
    }

    /** The resource, if the admin manages it; otherwise 404 (never 403, so ids cannot be probed). */
    private Resource managed(SessionUser me, long id) {
        Resource r = app.resources().getById(id);
        if (!AccessPolicy.canManageResource(me, r)) {
            throw new NotFoundException("Resource");
        }
        return r;
    }
}
