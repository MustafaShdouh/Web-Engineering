package edu.se432.lrs.web.api;

import edu.se432.lrs.config.AppServices;
import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.service.ResourceSearchService;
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

@WebServlet("/api/resources")
public class ResourcesApiServlet extends HttpServlet {
    private ResourceSearchService search;

    @Override
    public void init() throws ServletException {
        this.search = AppServices.from(getServletContext()).search();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SessionUser me = Forms.currentUser(req);
            ResourceSearchQuery query = ResourceSearchQuery.fromParams(Forms.params(req));
            Page<Resource> page = search.search(me, query);

            String ctx = req.getContextPath();
            List<Map<String, Object>> items = new ArrayList<>(page.getItems().size());
            for (Resource r : page.getItems()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", r.getId());
                item.put("name", r.getName());
                item.put("type", r.getType());
                item.put("typeLabel", r.getType() != null ? r.getType().getLabel() : null);
                item.put("faculty", r.getFacultyName());
                item.put("department", r.getDepartmentName());
                item.put("location", r.getLocation());
                item.put("capacity", r.getCapacity());
                item.put("status", r.getStatus());
                item.put("statusLabel", r.getStatus() != null ? r.getStatus().getLabel() : null);
                item.put("requiresTraining", r.isRequiresTraining());
                item.put("url", ctx + "/resources/view?id=" + r.getId());
                String imagePath = r.getImagePath();
                item.put("imageUrl", (imagePath == null || imagePath.isBlank())
                        ? null
                        : ctx + "/resources/image?id=" + r.getId());
                items.add(item);
            }

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("page", page.getPage());
            body.put("totalPages", page.getTotalPages());
            body.put("total", page.getTotal());
            body.put("items", items);
            Json.write(resp, HttpServletResponse.SC_OK, body);
        } catch (ValidationException e) {
            Json.error(resp, HttpServletResponse.SC_BAD_REQUEST, e.getCode(), firstError(e));
        } catch (ForbiddenException e) {
            Json.error(resp, HttpServletResponse.SC_FORBIDDEN, e.getCode(), e.getMessage());
        } catch (NotFoundException e) {
            Json.error(resp, HttpServletResponse.SC_NOT_FOUND, e.getCode(), e.getMessage());
        } catch (ConflictException e) {
            Json.error(resp, HttpServletResponse.SC_CONFLICT, e.getCode(), e.getMessage());
        } catch (AppException e) {
            getServletContext().log("Error in GET /api/resources", e);
            Json.error(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getCode(), "An unexpected error occurred.");
        } catch (Exception e) {
            getServletContext().log("Unexpected error in GET /api/resources", e);
            Json.error(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "ERROR", "An unexpected error occurred.");
        }
    }

    private static String firstError(ValidationException e) {
        Map<String, String> fieldErrors = e.getFieldErrors();
        if (fieldErrors != null && !fieldErrors.isEmpty()) {
            return fieldErrors.values().iterator().next();
        }
        return e.getMessage();
    }
}