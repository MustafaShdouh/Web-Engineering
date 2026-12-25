package edu.se432.lrs.web.admin;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Role;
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
 * GET  /admin/users/view?id=                    one account and its action cards
 * POST /admin/users/block, /unblock, /delete    id
 * POST /admin/users/role                        id, role, managedDepartmentId
 */
@WebServlet({"/admin/users/view", "/admin/users/block", "/admin/users/unblock", "/admin/users/delete",
        "/admin/users/role"})
public class UserServlet extends HttpServlet {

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
        if (!"/admin/users/view".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        render(req, resp, Forms.requireLong(req, "id"), null, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        long id = Forms.requireLong(req, "id");
        String next = "/admin/users/view?id=" + id;
        try {
            switch (req.getServletPath()) {
                case "/admin/users/block" -> {
                    users.block(me, id);
                    Flash.success(req, "User blocked.");
                }
                case "/admin/users/unblock" -> {
                    users.unblock(me, id);
                    Flash.success(req, "User unblocked.");
                }
                case "/admin/users/delete" -> {
                    users.delete(me, id);
                    Flash.success(req, "User deleted.");
                    next = "/admin/users";
                }
                case "/admin/users/role" -> {
                    try {
                        users.changeRole(me, id, Forms.enumOrNull(req, "role", Role.class),
                                Forms.intOrNull(req, "managedDepartmentId"));
                    } catch (ValidationException e) {
                        render(req, resp, id, Forms.params(req), e.getFieldErrors());
                        return;
                    }
                    Flash.success(req, "Role updated.");
                }
                default -> {
                    resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
                    return;
                }
            }
        } catch (ConflictException e) {
            Flash.error(req, e.getMessage());
        }
        Views.redirect(req, resp, next);
    }

    /** submitted = the role form as the admin sent it, or null to show the saved role. */
    private void render(HttpServletRequest req, HttpServletResponse resp, long id, Map<String, String> submitted,
                        Map<String, String> errors) throws ServletException, IOException {
        User user = users.getById(id);
        Map<String, String> form = submitted;
        if (form == null) {
            Integer managed = user.getManagedDepartmentId();
            form = Map.of("role", user.getRole().name(), "managedDepartmentId", managed == null ? "" : managed.toString());
        }
        req.setAttribute("user", user);
        req.setAttribute("departments", orgs.listDepartments(null));
        req.setAttribute("roles", List.of(Role.STUDENT, Role.FACULTY, Role.LAB_ADMIN));
        req.setAttribute("form", form);
        req.setAttribute("errors", errors);
        Views.render(req, resp, "admin/user");
    }
}
