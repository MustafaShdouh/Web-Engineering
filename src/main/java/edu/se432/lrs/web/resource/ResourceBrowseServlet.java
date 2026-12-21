package edu.se432.lrs.web.resource;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.service.OrgService;
import edu.se432.lrs.service.ResourceSearchService;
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

@WebServlet("/resources")
public class ResourceBrowseServlet extends HttpServlet {
    private static final List<String> FILTER_KEYS = List.of(
            "name", "type", "facultyId", "departmentId", "location",
            "status", "date", "startTime", "endTime", "minCapacity", "specs"
    );

    private ResourceSearchService search;
    private OrgService orgs;

    @Override
    public void init() throws ServletException {
        AppServices app = AppServices.from(getServletContext());
        this.search = app.search();
        this.orgs = app.orgs();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser me = Forms.currentUser(req);
        Map<String, String> params = Forms.params(req);

        ResourceSearchQuery query;
        Page<Resource> page;
        Integer selectedFacultyId = null;

        try {
            query = ResourceSearchQuery.fromParams(params);
            selectedFacultyId = query.getFacultyId();
            page = search.search(me, query);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            query = new ResourceSearchQuery();
            page = new Page<>(List.of(), 1, ResourceSearchQuery.DEFAULT_PAGE_SIZE, 0L);
            try {
                selectedFacultyId = Forms.intOrNull(req, "facultyId");
            } catch (ValidationException ignored) {
                selectedFacultyId = null;
            }
        }

        req.setAttribute("page", page);
        req.setAttribute("query", query);
        req.setAttribute("form", params);
        req.setAttribute("faculties", orgs.listFaculties());
        req.setAttribute("departments", orgs.listDepartments(selectedFacultyId));
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("statuses", ResourceStatus.values());
        req.setAttribute("baseUrl", buildBaseUrl(params));

        Views.render(req, resp, "resources/browse");
    }

    private static String buildBaseUrl(Map<String, String> params) {
        StringBuilder sb = new StringBuilder("/resources");
        char sep = '?';
        for (String key : FILTER_KEYS) {
            String value = params.get(key);
            if (value != null && !value.isBlank()) {
                sb.append(sep)
                        .append(key)
                        .append('=')
                        .append(URLEncoder.encode(value.trim(), StandardCharsets.UTF_8));
                sep = '&';
            }
        }
        return sb.toString();
    }
}