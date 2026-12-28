package edu.se432.lrs.web.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.storage.ImageStorage;
import edu.se432.lrs.web.util.Forms;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * GET /resources/image?id=: the image of a resource, for any logged-in user who may view the
 * resource (otherwise 404). Files live outside the WAR, so this servlet is the only way to get them.
 */
@WebServlet("/resources/image")
public class ImageServlet extends HttpServlet {

    private ResourceService resources;

    @Override
    public void init() throws ServletException {
        resources = AppServices.from(getServletContext()).resources();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Path file = resources.imageFor(Forms.currentUser(req), Forms.requireLong(req, "id"));
        resp.setCharacterEncoding((String) null);           // binary: no "; charset=UTF-8" on the type
        resp.setContentType(ImageStorage.contentType(file.getFileName().toString()));
        resp.setContentLengthLong(Files.size(file));
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "private, max-age=3600");
        Files.copy(file, resp.getOutputStream());
    }
}
