package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.factory.ResourceFactory;
import edu.se432.lrs.factory.ResourceFactoryProvider;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC implementation of {@link ResourceDao}. Every statement is a PreparedStatement with ?
 * placeholders. Every row is turned into the right subclass by
 * {@code ResourceFactoryProvider.forType(type).fromRow(rs)}: this class never decides the class itself.
 */
public class JdbcResourceDao implements ResourceDao {

    private static final String SELECT = "SELECT * FROM v_resource";

    private static final String INSERT_BASE = "INSERT INTO resource (type, category_id, name, description,"
            + " faculty_id, department_id, location, capacity, status, open_time, close_time, open_to_all,"
            + " image_path, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";

    private static final String UPDATE_BASE = "UPDATE resource SET category_id = ?, name = ?, description = ?,"
            + " faculty_id = ?, department_id = ?, location = ?, capacity = ?, open_time = ?, close_time = ?,"
            + " open_to_all = ?, updated_at = now() WHERE id = ?";

    public JdbcResourceDao() {
    }

    @Override
    public long insert(Connection c, Resource r) throws SQLException {
        long id;
        try (PreparedStatement ps = c.prepareStatement(INSERT_BASE)) {
            int i = 1;
            ps.setString(i++, r.getType().name());
            ps.setObject(i++, r.getCategoryId());
            ps.setString(i++, r.getName());
            ps.setString(i++, r.getDescription() == null ? "" : r.getDescription());
            ps.setInt(i++, r.getFacultyId());
            ps.setInt(i++, r.getDepartmentId());
            ps.setString(i++, r.getLocation());
            ps.setObject(i++, r.getCapacity());
            ps.setString(i++, (r.getStatus() == null ? ResourceStatus.AVAILABLE : r.getStatus()).name());
            ps.setObject(i++, r.getOpenTime());
            ps.setObject(i++, r.getCloseTime());
            ps.setBoolean(i++, r.isOpenToAll());
            ps.setString(i++, r.getImagePath());
            ps.setObject(i, r.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getLong(1);
            }
        }
        ResourceFactory factory = ResourceFactoryProvider.forType(r.getType());
        try (PreparedStatement ps = c.prepareStatement(factory.insertSpecificSql())) {
            int next = factory.bindSpecific(ps, 1, r);
            ps.setLong(next, id);
            ps.executeUpdate();
        }
        r.setId(id);
        return id;
    }

    @Override
    public void update(Connection c, Resource r) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(UPDATE_BASE)) {
            int i = 1;
            ps.setObject(i++, r.getCategoryId());
            ps.setString(i++, r.getName());
            ps.setString(i++, r.getDescription() == null ? "" : r.getDescription());
            ps.setInt(i++, r.getFacultyId());
            ps.setInt(i++, r.getDepartmentId());
            ps.setString(i++, r.getLocation());
            ps.setObject(i++, r.getCapacity());
            ps.setObject(i++, r.getOpenTime());
            ps.setObject(i++, r.getCloseTime());
            ps.setBoolean(i++, r.isOpenToAll());
            ps.setLong(i, r.getId());
            ps.executeUpdate();
        }
        ResourceFactory factory = ResourceFactoryProvider.forType(r.getType());
        try (PreparedStatement ps = c.prepareStatement(factory.updateSpecificSql())) {
            int next = factory.bindSpecific(ps, 1, r);
            ps.setLong(next, r.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM resource WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Optional<Resource> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Resource> findByIds(Connection c, List<Long> ids) throws SQLException {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Resource> byId = new HashMap<>();
        Array array = c.createArrayOf("bigint", ids.toArray());
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE id = ANY(?)")) {
            ps.setArray(1, array);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Resource r = map(rs);
                    byId.put(r.getId(), r);
                }
            }
        } finally {
            array.free();
        }
        List<Resource> ordered = new ArrayList<>(ids.size());
        for (Long id : ids) {
            Resource r = byId.get(id);
            if (r != null) {
                ordered.add(r);
            }
        }
        return ordered;
    }

    @Override
    public Optional<Resource> lockForUpdate(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM resource WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
            }
        }
        return findById(c, id);
    }

    @Override
    public Page<Resource> findForManagement(Connection c, Integer departmentId, ResourceType type,
                                            ResourceStatus status, String q, int page, int size)
            throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE TRUE");
        List<Object> params = new ArrayList<>();
        if (departmentId != null) {
            where.append(" AND department_id = ?");
            params.add(departmentId);
        }
        if (type != null) {
            where.append(" AND type = ?");
            params.add(type.name());
        }
        if (status != null) {
            where.append(" AND status = ?");
            params.add(status.name());
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + escapeLike(q) + "%";
            where.append(" AND (lower(name) LIKE ? ESCAPE '\\' OR lower(location) LIKE ? ESCAPE '\\')");
            params.add(like);
            params.add(like);
        }
        long total;
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM v_resource" + where)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getLong(1);
            }
        }
        int p = Math.max(1, page);
        List<Resource> items = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + where + " ORDER BY lower(name), id LIMIT ? OFFSET ?")) {
            int next = bind(ps, params);
            ps.setInt(next++, size);
            ps.setLong(next, (p - 1L) * size);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(map(rs));
                }
            }
        }
        return new Page<>(items, p, size, total);
    }

    @Override
    public void updateStatus(Connection c, long id, ResourceStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE resource SET status = ?, updated_at = now() WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void updateImagePath(Connection c, long id, String imagePath) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE resource SET image_path = ?, updated_at = now() WHERE id = ?")) {
            ps.setString(1, imagePath);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean categoryMatchesType(Connection c, int categoryId, ResourceType type) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM resource_category WHERE id = ? AND resource_type = ?")) {
            ps.setInt(1, categoryId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The factory for the row's type builds the object: the Factory Method at work. */
    private static Resource map(ResultSet rs) throws SQLException {
        return ResourceFactoryProvider.forType(rs.getString("type")).fromRow(rs);
    }

    private static int bind(PreparedStatement ps, List<Object> params) throws SQLException {
        int i = 1;
        for (Object p : params) {
            ps.setObject(i++, p);
        }
        return i;
    }

    /** Makes % and _ typed by the user match literally inside LIKE. */
    private static String escapeLike(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
