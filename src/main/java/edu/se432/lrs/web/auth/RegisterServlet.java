package edu.se432.lrs.web.auth;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.RegistrationForm;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.service.AuthService;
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
import java.util.List;
import java.util.Map;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private AuthService auth;
    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        auth = app.auth();
        orgs = app.orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (Forms.currentUser(req) != null) {
            Views.redirect(req, resp, "/");
            return;
        }
        render(req, resp, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (Forms.currentUser(req) != null) {
            Views.redirect(req, resp, "/");
            return;
        }
        try {
            auth.register(bind(req));
            Flash.success(req, "Account created. You can now log in.");
            Views.redirect(req, resp, "/login");
        } catch (ValidationException e) {
            render(req, resp, e.getFieldErrors());
        } catch (ConflictException e) {
            switch (e.getCode()) {                           // shown under the field it is about
                case "EMAIL_TAKEN" -> render(req, resp, Map.of("email", e.getMessage()));
                case "UNIVERSITY_ID_TAKEN" -> render(req, resp, Map.of("universityId", e.getMessage()));
                default -> {
                    req.setAttribute("error", e.getMessage());
                    render(req, resp, Map.of());
                }
            }
        }
    }

    private static RegistrationForm bind(HttpServletRequest req) {
        RegistrationForm f = new RegistrationForm();
        f.setFullName(req.getParameter("fullName"));
        f.setEmail(req.getParameter("email"));
        f.setPassword(req.getParameter("password"));
        f.setConfirmPassword(req.getParameter("confirmPassword"));
        f.setUniversityId(req.getParameter("universityId"));
        f.setFacultyId(Forms.intOrNull(req, "facultyId"));
        f.setDepartmentId(Forms.intOrNull(req, "departmentId"));
        f.setAccountType(Forms.enumOrNull(req, "accountType", Role.class));
        return f;
    }

    /** The form again with everything the user typed, except the passwords. */
    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors)
            throws ServletException, IOException {
        Map<String, String> form = Forms.params(req);
        form.remove("password");
        form.remove("confirmPassword");
        Integer facultyId;
        try {
            facultyId = Forms.intOrNull(req, "facultyId");
        } catch (ValidationException e) {
            facultyId = null;
        }
        req.setAttribute("faculties", orgs.listFaculties());
        req.setAttribute("departments", facultyId == null ? List.of() : orgs.listDepartments(facultyId));
        req.setAttribute("form", form);
        req.setAttribute("errors", errors);
        Views.render(req, resp, "auth/register");
    }
}
