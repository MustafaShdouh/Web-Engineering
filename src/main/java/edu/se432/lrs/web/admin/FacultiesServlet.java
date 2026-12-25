package edu.se432.lrs.web.admin;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.service.OrgService;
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
 * GET  /admin/faculties          list + create form
 * POST /admin/faculties          create (name)
 * POST /admin/faculties/update   rename (id, name)
 * POST /admin/faculties/delete   delete (id); refused while in use
 */
@WebServlet({"/admin/faculties", "/admin/faculties/update", "/admin/faculties/delete"})
public class FacultiesServlet extends HttpServlet {

    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        orgs = AppServices.from(getServletContext()).orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/admin/faculties".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        render(req, resp, Map.of(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        String name = req.getParameter("name");
        try {
            if (path.endsWith("/update")) {
                orgs.renameFaculty(OrgParams.id(req), name);
                Flash.success(req, "Faculty renamed.");
            } else if (path.endsWith("/delete")) {
                orgs.deleteFaculty(OrgParams.id(req));
                Flash.success(req, "Faculty deleted.");
            } else {
                orgs.createFaculty(name);
                Flash.success(req, "Faculty created.");
            }
        } catch (ValidationException e) {
            if (path.equals("/admin/faculties")) {
                render(req, resp, e.getFieldErrors(), Forms.params(req));
                return;
            }
            Flash.error(req, e.getMessage());                // inline row: one line at the top is enough
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, "/admin/faculties");
    }

    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors,
                        Map<String, String> form) throws ServletException, IOException {
        req.setAttribute("faculties", orgs.listFaculties());
        req.setAttribute("errors", errors);
        req.setAttribute("form", form);
        Views.render(req, resp, "admin/faculties");
    }
}
