package edu.se432.lrs.web.api;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Department;
import edu.se432.lrs.service.OrgService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Json;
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

/** GET /api/departments?facultyId=3 -> [{"id":5,"name":"..."}]. Public: the register form needs it. */
@WebServlet("/api/departments")
public class DepartmentsApiServlet extends HttpServlet {

    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        orgs = AppServices.from(getServletContext()).orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer facultyId;
        try {
            facultyId = Forms.intOrNull(req, "facultyId");
        } catch (ValidationException e) {
            facultyId = null;
        }
        if (facultyId == null) {
            Json.error(resp, HttpServletResponse.SC_BAD_REQUEST, "VALIDATION", "Choose a faculty.");
            return;
        }
        List<Map<String, Object>> body = new ArrayList<>();
        for (Department d : orgs.listDepartments(facultyId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", d.getId());
            item.put("name", d.getName());
            body.add(item);
        }
        Json.write(resp, HttpServletResponse.SC_OK, body);
    }
}
