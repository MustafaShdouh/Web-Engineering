package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.CategoryDao;
import edu.se432.lrs.model.ResourceCategory;
import edu.se432.lrs.model.ResourceType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link CategoryDao}. */
public class JdbcCategoryDao implements CategoryDao {

    public JdbcCategoryDao() {
    }

    @Override
    public List<ResourceCategory> list(Connection c, ResourceType type) throws SQLException {
        String sql = "SELECT id, resource_type, name FROM resource_category"
                + " WHERE (?::varchar IS NULL OR resource_type = ?) ORDER BY resource_type, lower(name)";
        List<ResourceCategory> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String t = type == null ? null : type.name();
            ps.setString(1, t);
            ps.setString(2, t);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(map(rs));
                }
            }
        }
        return out;
    }

    @Override
    public Optional<ResourceCategory> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, resource_type, name FROM resource_category WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public int insert(Connection c, ResourceType type, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO resource_category (resource_type, name) VALUES (?, ?) RETURNING id")) {
            ps.setString(1, type.name());
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Override
    public void rename(Connection c, int id, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE resource_category SET name = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM resource_category WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private static ResourceCategory map(ResultSet rs) throws SQLException {
        ResourceCategory cat = new ResourceCategory();
        cat.setId(rs.getInt("id"));
        cat.setResourceType(ResourceType.valueOf(rs.getString("resource_type")));
        cat.setName(rs.getString("name"));
        return cat;
    }
}
