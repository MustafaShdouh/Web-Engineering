package edu.se432.lrs.search;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Search parameters for browsing resources (owner S3, A.7). */
public class ResourceSearchQuery {

    public static final int DEFAULT_PAGE_SIZE = 20;

    private String name;
    private ResourceType type;
    private Integer facultyId;
    private Integer departmentId;
    private String location;
    private ResourceStatus status;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer minCapacity;
    private String specs;
    private int page = 1;

    public ResourceSearchQuery() {
    }

    public static ResourceSearchQuery fromParams(Map<String, String> params) {
        ResourceSearchQuery q = new ResourceSearchQuery();
        if (params == null || params.isEmpty()) {
            return q;
        }

        Map<String, String> errors = new LinkedHashMap<>();

        q.setName(trimToNull(params.get("name")));
        q.setLocation(trimToNull(params.get("location")));
        q.setSpecs(trimToNull(params.get("specs")));

        String typeRaw = trimToNull(params.get("type"));
        if (typeRaw != null) {
            try {
                q.setType(ResourceType.valueOf(typeRaw.toUpperCase()));
            } catch (IllegalArgumentException e) {
                errors.put("type", "Invalid resource type.");
            }
        }

        String facultyRaw = trimToNull(params.get("facultyId"));
        if (facultyRaw != null) {
            try {
                q.setFacultyId(Integer.parseInt(facultyRaw));
            } catch (NumberFormatException e) {
                errors.put("facultyId", "Invalid faculty ID.");
            }
        }

        String departmentRaw = trimToNull(params.get("departmentId"));
        if (departmentRaw != null) {
            try {
                q.setDepartmentId(Integer.parseInt(departmentRaw));
            } catch (NumberFormatException e) {
                errors.put("departmentId", "Invalid department ID.");
            }
        }

        String statusRaw = trimToNull(params.get("status"));
        if (statusRaw != null) {
            try {
                q.setStatus(ResourceStatus.valueOf(statusRaw.toUpperCase()));
            } catch (IllegalArgumentException e) {
                errors.put("status", "Invalid resource status.");
            }
        }

        String minCapRaw = trimToNull(params.get("minCapacity"));
        if (minCapRaw != null) {
            try {
                int cap = Integer.parseInt(minCapRaw);
                if (cap < 0) {
                    errors.put("minCapacity", "Minimum capacity cannot be negative.");
                } else {
                    q.setMinCapacity(cap);
                }
            } catch (NumberFormatException e) {
                errors.put("minCapacity", "Invalid minimum capacity.");
            }
        }

        String pageRaw = trimToNull(params.get("page"));
        if (pageRaw != null) {
            try {
                int p = Integer.parseInt(pageRaw);
                if (p < 1) {
                    errors.put("page", "Page must be at least 1.");
                } else {
                    q.setPage(p);
                }
            } catch (NumberFormatException e) {
                errors.put("page", "Invalid page number.");
            }
        }

        String dateRaw = trimToNull(params.get("date"));
        String startRaw = trimToNull(params.get("startTime"));
        String endRaw = trimToNull(params.get("endTime"));

        if (dateRaw != null) {
            try {
                LocalDate parsed = LocalDate.parse(dateRaw);
                if (parsed.getYear() < 1 || parsed.getYear() > 9999) {
                    errors.put("date", "Enter a valid date.");
                } else {
                    q.setDate(parsed);
                }
            } catch (DateTimeParseException e) {
                errors.put("date", "Invalid date format (expected YYYY-MM-DD).");
            }
        }
        if (startRaw != null) {
            try {
                q.setStartTime(LocalTime.parse(startRaw));
            } catch (DateTimeParseException e) {
                errors.put("startTime", "Invalid start time format (expected HH:MM).");
            }
        }
        if (endRaw != null) {
            try {
                q.setEndTime(LocalTime.parse(endRaw));
            } catch (DateTimeParseException e) {
                errors.put("endTime", "Invalid end time format (expected HH:MM).");
            }
        }

        boolean anyTimeParam = dateRaw != null || startRaw != null || endRaw != null;
        if (anyTimeParam) {
            if (dateRaw == null) {
                errors.put("date", "Date is required when filtering by time.");
            }
            if (startRaw == null) {
                errors.put("startTime", "Start time is required when filtering by date/time.");
            }
            if (endRaw == null) {
                errors.put("endTime", "End time is required when filtering by date/time.");
            }
            if (q.getStartTime() != null && q.getEndTime() != null && !q.getEndTime().isAfter(q.getStartTime())) {
                errors.put("endTime", "End time must be after start time.");
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        return q;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ResourceType getType() {
        return type;
    }

    public void setType(ResourceType type) {
        this.type = type;
    }

    public Integer getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(Integer facultyId) {
        this.facultyId = facultyId;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Integer getMinCapacity() {
        return minCapacity;
    }

    public void setMinCapacity(Integer minCapacity) {
        this.minCapacity = minCapacity;
    }

    public String getSpecs() {
        return specs;
    }

    public void setSpecs(String specs) {
        this.specs = specs;
    }

    public int getPage() {
        return Math.max(1, page);
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return DEFAULT_PAGE_SIZE;
    }
}