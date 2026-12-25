package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.SettingsDao;
import edu.se432.lrs.model.SystemSettings;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class JdbcSettingsDao implements SettingsDao {

    @Override
    public SystemSettings load(Connection c) throws SQLException {
        String sql = "SELECT max_reservation_minutes, max_days_ahead, default_open_time, default_close_time, updated_at"
                + " FROM system_settings WHERE id = 1";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("system_settings is empty; run db/seed.sql");
            }
            SystemSettings s = new SystemSettings();
            s.setMaxReservationMinutes(rs.getInt("max_reservation_minutes"));
            s.setMaxDaysAhead(rs.getInt("max_days_ahead"));
            s.setDefaultOpenTime(rs.getObject("default_open_time", LocalTime.class));
            s.setDefaultCloseTime(rs.getObject("default_close_time", LocalTime.class));
            s.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            return s;
        }
    }

    @Override
    public void save(Connection c, SystemSettings s, long updatedBy) throws SQLException {
        String sql = "UPDATE system_settings SET max_reservation_minutes = ?, max_days_ahead = ?,"
                + " default_open_time = ?, default_close_time = ?, updated_at = now(), updated_by = ? WHERE id = 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getMaxReservationMinutes());
            ps.setInt(2, s.getMaxDaysAhead());
            ps.setObject(3, s.getDefaultOpenTime());
            ps.setObject(4, s.getDefaultCloseTime());
            ps.setLong(5, updatedBy);
            ps.executeUpdate();
        }
    }
}
