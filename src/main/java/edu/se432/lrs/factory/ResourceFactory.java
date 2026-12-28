package edu.se432.lrs.factory;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The Factory Method pattern (course spec section 4).
 *
 * <p>{@link #createResource()} is THE factory method: every concrete factory returns a new object of
 * its own type. The two public methods {@link #fromForm} and {@link #fromRow} are final template
 * methods: they do the steps that are the same for every type (the common fields) and call the
 * subclass for the steps that differ (the type-specific fields). Nobody outside this package ever
 * writes {@code new Laboratory()} or a {@code switch} on the type.
 *
 * <p>The factory also knows how its type is written to its own subtype table
 * ({@link #insertSpecificSql()}, {@link #updateSpecificSql()}, {@link #bindSpecific}), so the DAO
 * stays free of any per-type code. Table and column names are constants, never user input.
 */
public abstract class ResourceFactory {

    // ------------------------------------------------------------------ template methods

    /**
     * Builds a resource from submitted form values (A.11 names). Validates every common and every
     * specific field and throws ONE {@link ValidationException} holding all errors together.
     * Fields that need the database (department exists, category belongs to type, unique serial)
     * are checked by the service and the database, not here.
     */
    public final Resource fromForm(Map<String, String> params) {
        Map<String, String> errors = new LinkedHashMap<>();
        Resource r = createResource();
        fillCommon(r, params, errors);
        fillSpecific(r, params, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return r;
    }

    /** Builds a resource from the current row of a query on the v_resource view. */
    public final Resource fromRow(ResultSet rs) throws SQLException {
        Resource r = createResource();
        r.setId(rs.getLong("id"));
        r.setCategoryId(rs.getObject("category_id", Integer.class));
        r.setCategoryName(rs.getString("category_name"));
        r.setName(rs.getString("name"));
        r.setDescription(rs.getString("description"));
        r.setFacultyId(rs.getInt("faculty_id"));
        r.setFacultyName(rs.getString("faculty_name"));
        r.setDepartmentId(rs.getInt("department_id"));
        r.setDepartmentName(rs.getString("department_name"));
        r.setLocation(rs.getString("location"));
        r.setCapacity(rs.getObject("capacity", Integer.class));
        r.setStatus(ResourceStatus.valueOf(rs.getString("status")));
        r.setOpenTime(rs.getObject("open_time", LocalTime.class));
        r.setCloseTime(rs.getObject("close_time", LocalTime.class));
        r.setOpenToAll(rs.getBoolean("open_to_all"));
        r.setImagePath(rs.getString("image_path"));
        r.setCreatedBy(rs.getObject("created_by", Long.class));
        r.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        r.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
        mapSpecific(r, rs);
        return r;
    }

    /**
     * The reverse of {@link #fromForm}: the values of {@code r} under the form field names, used to
     * pre-fill the edit form. Template method too: common fields here, specific ones in the subclass.
     */
    public final Map<String, String> toForm(Resource r) {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("type", getType().name());
        f.put("name", r.getName());
        f.put("description", r.getDescription());
        put(f, "categoryId", r.getCategoryId());
        f.put("departmentId", String.valueOf(r.getDepartmentId()));
        f.put("location", r.getLocation());
        put(f, "capacity", r.getCapacity());
        put(f, "openTime", r.getOpenTime());
        put(f, "closeTime", r.getCloseTime());
        if (r.isOpenToAll()) {
            f.put("openToAll", "on");
        }
        formSpecific(r, f);
        return f;
    }

    // ------------------------------------------------------------------ steps for the subclasses

    /** THE factory method: returns a new, empty object of this factory's type. */
    protected abstract Resource createResource();

    /** Reads and validates the type-specific form fields into {@code r}; writes problems into {@code errors}. */
    protected abstract void fillSpecific(Resource r, Map<String, String> params, Map<String, String> errors);

    /** Reads the type-specific columns of the current v_resource row into {@code r}. */
    protected abstract void mapSpecific(Resource r, ResultSet rs) throws SQLException;

    /** Writes the type-specific values of {@code r} into the form map (reverse of fillSpecific). */
    protected abstract void formSpecific(Resource r, Map<String, String> form);

    public abstract ResourceType getType();

    /** True when the common field {@code capacity} must be filled for this type. */
    protected boolean isCapacityRequired() {
        return false;
    }

    /** Name of this type's subtype table, e.g. {@code laboratory}. */
    protected abstract String specificTable();

    /** Columns of the subtype table other than resource_id, in the order {@link #bindSpecific} binds them. */
    protected abstract List<String> specificColumns();

    /**
     * Binds the specific values of {@code r} in {@link #specificColumns()} order, starting at
     * {@code index}. Returns the next free parameter index.
     */
    public abstract int bindSpecific(PreparedStatement ps, int index, Resource r) throws SQLException;

    // ------------------------------------------------------------------ SQL for the subtype table

    /** {@code INSERT INTO <table> (<cols>, resource_id) VALUES (?, ..., ?)}: bind the specific values, then the id. */
    public final String insertSpecificSql() {
        List<String> cols = specificColumns();
        String marks = cols.stream().map(c -> "?").collect(Collectors.joining(", "));
        return "INSERT INTO " + specificTable() + " (" + String.join(", ", cols) + ", resource_id) VALUES ("
                + marks + ", ?)";
    }

    /** {@code UPDATE <table> SET a = ?, b = ? WHERE resource_id = ?}: bind the specific values, then the id. */
    public final String updateSpecificSql() {
        String sets = specificColumns().stream().map(c -> c + " = ?").collect(Collectors.joining(", "));
        return "UPDATE " + specificTable() + " SET " + sets + " WHERE resource_id = ?";
    }

    // ------------------------------------------------------------------ common fields

    private void fillCommon(Resource r, Map<String, String> p, Map<String, String> errors) {
        r.setName(text(p, errors, "name", 2, 120, true));
        String description = text(p, errors, "description", 0, 2000, false);
        r.setDescription(description == null ? "" : description);
        r.setCategoryId(integer(p, errors, "categoryId", null, false));
        Integer departmentId = integer(p, errors, "departmentId", 1, true);
        if (departmentId != null) {
            r.setDepartmentId(departmentId);
        }
        r.setLocation(text(p, errors, "location", 2, 160, true));
        r.setCapacity(integer(p, errors, "capacity", 1, isCapacityRequired()));
        fillHours(r, p, errors);
        r.setOpenToAll(checkbox(p, "openToAll"));
        r.setStatus(ResourceStatus.AVAILABLE);
    }

    private static void fillHours(Resource r, Map<String, String> p, Map<String, String> errors) {
        String open = p.get("openTime");
        String close = p.get("closeTime");
        if (isBlank(open) && isBlank(close)) {
            return;                                  // null = use the system default hours
        }
        if (isBlank(open) || isBlank(close)) {
            errors.put(isBlank(open) ? "openTime" : "closeTime",
                    "Give both opening and closing time, or leave both empty.");
            return;
        }
        LocalTime o = time(open, "openTime", errors);
        LocalTime c = time(close, "closeTime", errors);
        if (o != null && c != null && !o.isBefore(c)) {
            errors.put("closeTime", "Closing time must be after opening time.");
        }
        r.setOpenTime(o);
        r.setCloseTime(c);
    }

    // ------------------------------------------------------------------ validation helpers (used by subclasses)

    /** Trimmed text with a length between min and max; null when absent and not required. */
    protected static String text(Map<String, String> p, Map<String, String> errors, String field,
                                 int min, int max, boolean required) {
        String v = p.get(field);
        v = v == null ? null : v.trim();
        if (v == null || v.isEmpty()) {
            if (required) {
                errors.put(field, "This field is required.");
            }
            return null;
        }
        if (v.length() < min || v.length() > max) {
            errors.put(field, min <= 1 ? "Must be at most " + max + " characters."
                    : "Must be between " + min + " and " + max + " characters.");
        }
        return v;
    }

    /** Whole number not smaller than {@code min} (when min is given); null when absent and not required. */
    protected static Integer integer(Map<String, String> p, Map<String, String> errors, String field,
                                     Integer min, boolean required) {
        String v = p.get(field);
        if (isBlank(v)) {
            if (required) {
                errors.put(field, "This field is required.");
            }
            return null;
        }
        try {
            int n = Integer.parseInt(v.trim());
            if (min != null && n < min) {
                errors.put(field, min == 0 ? "Must be 0 or more." : "Must be " + min + " or more.");
            }
            return n;
        } catch (NumberFormatException e) {
            errors.put(field, "Must be a whole number.");
            return null;
        }
    }

    /** Puts {@code value.toString()} under {@code field}, or nothing when value is null. */
    protected static void put(Map<String, String> form, String field, Object value) {
        if (value != null) {
            form.put(field, value.toString());
        }
    }

    /** An HTML checkbox sends "on" when ticked and nothing when not. */
    protected static boolean checkbox(Map<String, String> p, String field) {
        String v = p.get(field);
        return v != null && (v.equalsIgnoreCase("on") || v.equalsIgnoreCase("true"));
    }

    private static LocalTime time(String v, String field, Map<String, String> errors) {
        try {
            return LocalTime.parse(v.trim());
        } catch (DateTimeParseException e) {
            errors.put(field, "Use the format HH:mm.");
            return null;
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
