package edu.se432.lrs.web.admin;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Department;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GET  /admin/departments          list grouped by faculty + create form
 * POST /admin/departments          create (facultyId, name)
 * POST /admin/departments/update   change (id, facultyId, name)
 * POST /admin/departments/delete   delete (id); refused while in use
 */
@WebServlet({"/admin/departments", "/admin/departments/update", "/admin/departments/delete"})
public class DepartmentsServlet extends HttpServlet {

    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        orgs = AppServices.from(getServletContext()).orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/admin/departments".equals(req.getServletPath())) {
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
                orgs.updateDepartment(OrgParams.id(req), OrgParams.facultyId(req), name);
                Flash.success(req, "Department updated.");
            } else if (path.endsWith("/delete")) {
                orgs.deleteDepartment(OrgParams.id(req));
                Flash.success(req, "Department deleted.");
            } else {
                orgs.createDepartment(OrgParams.facultyId(req), name);
                Flash.success(req, "Department created.");
            }
        } catch (ValidationException e) {
            if (path.equals("/admin/departments")) {
                render(req, resp, e.getFieldErrors(), Forms.params(req));
                return;
            }
            Flash.error(req, e.getMessage());                // inline row: one line at the top is enough
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, "/admin/departments");
    }

    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors,
                        Map<String, String> form) throws ServletException, IOException {
        Map<String, List<Department>> byFaculty = new LinkedHashMap<>();
        for (Department d : orgs.listDepartments(null)) {
            byFaculty.computeIfAbsent(d.getFacultyName(), k -> new ArrayList<>()).add(d);
        }
        req.setAttribute("byFaculty", byFaculty);
        req.setAttribute("faculties", orgs.listFaculties());
        req.setAttribute("errors", errors);
        req.setAttribute("form", form);
        Views.render(req, resp, "admin/departments");
    }
}
