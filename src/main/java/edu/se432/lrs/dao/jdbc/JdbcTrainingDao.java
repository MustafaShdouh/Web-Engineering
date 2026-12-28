package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.model.TrainingAuthorization;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** JDBC implementation of {@link TrainingDao}. */
public class JdbcTrainingDao implements TrainingDao {

    public JdbcTrainingDao() {
    }

    @Override
    public boolean exists(Connection c, long userId, long resourceId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM training_authorization WHERE user_id = ? AND resource_id = ?")) {
            ps.setLong(1, userId);
            ps.setLong(2, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public Set<Long> resourceIdsFor(Connection c, long userId) throws SQLException {
        Set<Long> ids = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT resource_id FROM training_authorization WHERE user_id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
        }
        return ids;
    }

    @Override
    public void grant(Connection c, long userId, long resourceId, long grantedBy) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO training_authorization"
                + " (user_id, resource_id, granted_by) VALUES (?, ?, ?) ON CONFLICT DO NOTHING")) {
            ps.setLong(1, userId);
            ps.setLong(2, resourceId);
            ps.setLong(3, grantedBy);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean revoke(Connection c, long userId, long resourceId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM training_authorization WHERE user_id = ? AND resource_id = ?")) {
            ps.setLong(1, userId);
            ps.setLong(2, resourceId);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public List<TrainingAuthorization> listByResource(Connection c, long resourceId) throws SQLException {
        String sql = "SELECT t.user_id, u.full_name, u.email, t.resource_id, t.granted_by, g.full_name AS granted_by_name,"
                + " t.granted_at FROM training_authorization t"
                + " JOIN app_user u ON u.id = t.user_id"
                + " LEFT JOIN app_user g ON g.id = t.granted_by"
                + " WHERE t.resource_id = ? ORDER BY lower(u.full_name), u.id";
        List<TrainingAuthorization> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TrainingAuthorization t = new TrainingAuthorization();
                    t.setUserId(rs.getLong("user_id"));
                    t.setUserFullName(rs.getString("full_name"));
                    t.setUserEmail(rs.getString("email"));
                    t.setResourceId(rs.getLong("resource_id"));
                    t.setGrantedBy(rs.getObject("granted_by", Long.class));
                    t.setGrantedByName(rs.getString("granted_by_name"));
                    t.setGrantedAt(rs.getObject("granted_at", LocalDateTime.class));
                    out.add(t);
                }
            }
        }
        return out;
    }
}
