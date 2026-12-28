package edu.se432.lrs.web.profile;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ProfileForm;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;
import edu.se432.lrs.service.OrgService;
import edu.se432.lrs.service.UserService;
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

/**
 * GET  /profile           the user's own data and two forms
 * POST /profile           change name, faculty, department
 * POST /profile/password  change the password
 * The user id always comes from the session, never from a parameter.
 */
@WebServlet({"/profile", "/profile/password"})
public class ProfileServlet extends HttpServlet {

    private UserService users;
    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        users = app.users();
        orgs = app.orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/profile".equals(req.getServletPath())) {
            Views.redirect(req, resp, "/profile");
            return;
        }
        render(req, resp, null, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/profile/password".equals(req.getServletPath())) {
            changePassword(req, resp);
        } else {
            updateProfile(req, resp);
        }
    }

    private void updateProfile(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            ProfileForm f = new ProfileForm();
            f.setFullName(req.getParameter("fullName"));
            f.setFacultyId(Forms.intOrNull(req, "facultyId"));
            f.setDepartmentId(Forms.intOrNull(req, "departmentId"));
            User updated = users.updateProfile(Forms.currentUser(req).getId(), f);
            req.getSession().setAttribute("currentUser", SessionUser.from(updated));
            Flash.success(req, "Profile updated.");
            Views.redirect(req, resp, "/profile");
        } catch (ValidationException e) {
            render(req, resp, Forms.params(req), e.getFieldErrors());
        }
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            users.changePassword(Forms.currentUser(req).getId(), req.getParameter("currentPassword"),
                    req.getParameter("newPassword"), req.getParameter("confirmPassword"));
            Flash.success(req, "Password changed.");
            Views.redirect(req, resp, "/profile");
        } catch (ValidationException e) {
            render(req, resp, null, e.getFieldErrors());
        }
    }

    /** submitted = what the user typed in the profile form, or null to show the saved values. */
    private void render(HttpServletRequest req, HttpServletResponse resp, Map<String, String> submitted,
                        Map<String, String> errors) throws ServletException, IOException {
        User user = users.getById(Forms.currentUser(req).getId());
        Integer facultyId = user.getFacultyId();
        Map<String, String> form = submitted;
        if (form == null) {
            form = Map.of(
                    "fullName", user.getFullName(),
                    "facultyId", String.valueOf(user.getFacultyId()),
                    "departmentId", String.valueOf(user.getDepartmentId()));
        } else {
            try {
                facultyId = Forms.intOrNull(req, "facultyId");
            } catch (ValidationException e) {
                facultyId = null;
            }
        }
        req.setAttribute("user", user);
        req.setAttribute("faculties", orgs.listFaculties());
        req.setAttribute("departments", facultyId == null ? List.of() : orgs.listDepartments(facultyId));
        req.setAttribute("form", form);
        req.setAttribute("errors", errors);
        Views.render(req, resp, "profile/profile");
    }
}
