package edu.se432.lrs.web.manage.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.ResourceService;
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
import java.util.Map;

/** GET /manage/resources: the resources the admin manages, filtered by type, status and text. */
@WebServlet("/manage/resources")
public class ManageResourcesServlet extends HttpServlet {

    private ResourceService resources;

    @Override
    public void init() throws ServletException {
        resources = AppServices.from(getServletContext()).resources();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        ResourceType type = Forms.enumOrNull(req, "type", ResourceType.class);
        ResourceStatus status = Forms.enumOrNull(req, "status", ResourceStatus.class);
        Map<String, String> form = Forms.params(req);
        String q = form.get("q");

        Page<Resource> page = resources.listManaged(me, type, status, q, Forms.page(req));

        req.setAttribute("page", page);
        req.setAttribute("form", form);
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("statuses", ResourceStatus.values());
        req.setAttribute("pagerBase", "/manage/resources?type=" + enc(form.get("type"))
                + "&status=" + enc(form.get("status")) + "&q=" + enc(q));
        Views.render(req, resp, "manage/resources");
    }

    private static String enc(String v) {
        return v == null ? "" : URLEncoder.encode(v, StandardCharsets.UTF_8);
    }
}
