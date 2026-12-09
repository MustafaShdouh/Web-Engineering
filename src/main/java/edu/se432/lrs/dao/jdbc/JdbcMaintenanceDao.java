package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.model.MaintenanceStatus;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.SlotKind;
import edu.se432.lrs.model.TimeSlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMaintenanceDao implements MaintenanceDao {

    private static final String BASE_SELECT = """
            SELECT mw.id,
                   mw.resource_id,
                   r.name AS resource_name,
                   mw.start_at,
                   mw.end_at,
                   mw.reason,
                   mw.status,
                   mw.created_by,
                   u.full_name AS created_by_name,
                   mw.created_at
            FROM maintenance_window mw
            JOIN resource r ON r.id = mw.resource_id
            LEFT JOIN app_user u ON u.id = mw.created_by
            """;

    @Override
    public long insert(Connection c, MaintenanceWindow m) throws SQLException {
        String sql = """
                INSERT INTO maintenance_window (resource_id, start_at, end_at, reason, status, created_by)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        MaintenanceStatus status = m.getStatus() != null ? m.getStatus() : MaintenanceStatus.SCHEDULED;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, m.getResourceId());
            ps.setTimestamp(2, Timestamp.valueOf(m.getStartAt()));
            ps.setTimestamp(3, Timestamp.valueOf(m.getEndAt()));
            ps.setString(4, m.getReason());
            ps.setString(5, status.name());
            if (m.getCreatedBy() != null) {
                ps.setLong(6, m.getCreatedBy());
            } else {
                ps.setNull(6, Types.BIGINT);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Inserting maintenance_window returned no id");
                }
                long id = rs.getLong(1);
                m.setId(id);
                return id;
            }
        }
    }

    @Override
    public boolean cancel(Connection c, long id) throws SQLException {
        String sql = """
                UPDATE maintenance_window
                SET status = 'CANCELLED'
                WHERE id = ? AND status = 'SCHEDULED'
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Optional<MaintenanceWindow> findById(Connection c, long id) throws SQLException {
        String sql = BASE_SELECT + " WHERE mw.id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<MaintenanceWindow> findByResource(Connection c, long resourceId, boolean includePast)
            throws SQLException {
        String sql = BASE_SELECT
                + " WHERE mw.resource_id = ?"
                + (includePast ? "" : " AND mw.status = 'SCHEDULED' AND mw.end_at > now()")
                + " ORDER BY mw.start_at ASC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MaintenanceWindow> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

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
    public List<TimeSlot> findSlots(Connection c, long resourceId, LocalDateTime from, LocalDateTime to)
            throws SQLException {
        String sql = """
                SELECT start_at, end_at, reason
                FROM maintenance_window
                WHERE resource_id = ?
                  AND status = 'SCHEDULED'
                  AND start_at < ?
                  AND end_at > ?
                ORDER BY start_at ASC
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            ps.setTimestamp(2, Timestamp.valueOf(to));
            ps.setTimestamp(3, Timestamp.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) {
                List<TimeSlot> slots = new ArrayList<>();
                while (rs.next()) {
                    TimeSlot slot = new TimeSlot();
                    slot.setStart(rs.getObject("start_at", LocalDateTime.class));
                    slot.setEnd(rs.getObject("end_at", LocalDateTime.class));
                    slot.setKind(SlotKind.MAINTENANCE);
                    slot.setLabel("Maintenance: " + rs.getString("reason"));
                    slots.add(slot);
                }
                return slots;
            }
        }
    }

    private static MaintenanceWindow map(ResultSet rs) throws SQLException {
        MaintenanceWindow mw = new MaintenanceWindow();
        mw.setId(rs.getLong("id"));
        mw.setResourceId(rs.getLong("resource_id"));
        mw.setResourceName(rs.getString("resource_name"));
        mw.setStartAt(rs.getObject("start_at", LocalDateTime.class));
        mw.setEndAt(rs.getObject("end_at", LocalDateTime.class));
        mw.setReason(rs.getString("reason"));
        mw.setStatus(MaintenanceStatus.valueOf(rs.getString("status")));
        long createdBy = rs.getLong("created_by");
        mw.setCreatedBy(rs.wasNull() ? null : createdBy);
        mw.setCreatedByName(rs.getString("created_by_name"));
        mw.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return mw;
    }
}