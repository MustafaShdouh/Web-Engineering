package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.TimeSlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcMaintenanceDao implements MaintenanceDao {

    @Override
    public boolean existsOverlapping(Connection c, long resourceId, LocalDateTime start, LocalDateTime end)
            throws SQLException {
        String sql = """
                SELECT 1
                FROM maintenance_window
                WHERE resource_id = ?
                  AND status = 'SCHEDULED'
                  AND start_at < ?
                  AND end_at > ?
                LIMIT 1
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            ps.setTimestamp(2, Timestamp.valueOf(end));
            ps.setTimestamp(3, Timestamp.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public long insert(Connection c, MaintenanceWindow m) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public boolean cancel(Connection c, long id) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Optional<MaintenanceWindow> findById(Connection c, long id) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<MaintenanceWindow> findByResource(Connection c, long resourceId, boolean includePast)
            throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<TimeSlot> findSlots(Connection c, long resourceId, LocalDateTime from, LocalDateTime to)
            throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}