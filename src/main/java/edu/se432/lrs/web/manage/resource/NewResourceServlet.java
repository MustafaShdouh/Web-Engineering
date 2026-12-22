package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SessionUser;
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

/**
 * GET /manage/resources/new: without type, four cards to choose the type; with type, the form.
 * POST: creates the resource through ResourceService (which uses the factory for that type).
 */
@WebServlet("/manage/resources/new")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class NewResourceServlet extends HttpServlet {

    private AppServices app;

    @Override
    public void init() throws ServletException {
        app = AppServices.from(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        ResourceType type = Forms.enumOrNull(req, "type", ResourceType.class);
        ResourceFormModel.load(req, app, me, type);
        req.setAttribute("form", Map.of());
        Views.render(req, resp, "manage/resource-form");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        try {
            Part image = ResourceFormModel.imagePart(req);
            Resource r = app.resources().create(me, Forms.params(req), image);
            Flash.success(req, "Resource \"" + r.getName() + "\" created.");
            Views.redirect(req, resp, "/manage/resources");
        } catch (ResourceFormModel.TooLargeException e) {
            reRender(req, resp, me, Map.of("image", ImageStorage.TOO_LARGE), null);
        } catch (ValidationException e) {
            reRender(req, resp, me, e.getFieldErrors(), null);
        } catch (ConflictException e) {
            reRender(req, resp, me, Map.of(), e.getMessage());
        }
    }

    /** Shows the same form again with the errors and what the user typed. */
    private void reRender(HttpServletRequest req, HttpServletResponse resp, SessionUser me,
                          Map<String, String> errors, String error) throws ServletException, IOException {
        Map<String, String> form = safeParams(req);
        ResourceType type = typeOf(req);
        ResourceFormModel.load(req, app, me, type);
        req.setAttribute("errors", errors);
        req.setAttribute("error", error);
        req.setAttribute("form", form);
        Views.render(req, resp, "manage/resource-form");
    }

    /** The type comes from the query string (?type=...) so it survives a failed multipart upload. */
    private static ResourceType typeOf(HttpServletRequest req) {
        String code = ResourceFormModel.queryParam(req, "type");
        try {
            return code == null ? null : ResourceType.valueOf(code);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** After an oversize upload Tomcat may refuse to read the body; keep whatever is readable. */
    private static Map<String, String> safeParams(HttpServletRequest req) {
        try {
            return Forms.params(req);
        } catch (IllegalStateException e) {
            return Map.of();
        }
    }
}
