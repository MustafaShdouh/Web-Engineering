package edu.se432.lrs.web.admin;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.service.UserService;
import edu.se432.lrs.web.util.Forms;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** GET /admin/users : searchable list of all accounts, 20 per page. */
@WebServlet("/admin/users")
public class UsersServlet extends HttpServlet {

    private UserService users;

    @Override
    public void init() throws ServletException {
        users = AppServices.from(getServletContext()).users();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> form = Forms.params(req);
        req.setAttribute("page", users.search(form.get("q"),
                Forms.enumOrNull(req, "role", Role.class),
                Forms.enumOrNull(req, "status", UserStatus.class),
                Forms.page(req)));
        req.setAttribute("roles", Role.values());
        req.setAttribute("statuses", UserStatus.values());
        req.setAttribute("form", form);
        req.setAttribute("pagerBase", pagerBase(form));
        Views.render(req, resp, "admin/users");
    }

    /** The list URL with the current filters, so the page links keep them. */
    private static String pagerBase(Map<String, String> form) {
        StringBuilder sb = new StringBuilder("/admin/users");
        char sep = '?';
        for (String key : List.of("q", "role", "status")) {
            if (form.containsKey(key)) {
                sb.append(sep).append(key).append('=')
                        .append(URLEncoder.encode(form.get(key), StandardCharsets.UTF_8));
                sep = '&';
            }
        }
        return sb.toString();
    }
}
