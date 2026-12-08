package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of {@link ReservationHistoryDao}. */
public class JdbcReservationHistoryDao implements ReservationHistoryDao {

    public JdbcReservationHistoryDao() {
    }

    @Override
    public void insert(Connection c, long reservationId, ReservationStatus from, ReservationStatus to,
                       Long actorId, String note) throws SQLException {
        String sql = "INSERT INTO reservation_history (reservation_id, from_status, to_status, actor_id, note)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, reservationId);
            ps.setString(2, from == null ? null : from.name());
            ps.setString(3, to.name());
            ps.setObject(4, actorId);
            ps.setString(5, note);
            ps.executeUpdate();
        }
    }

    @Override
    public List<ReservationHistoryEntry> findByReservation(Connection c, long reservationId) throws SQLException {
        // id breaks ties: several changes in one transaction share the same changed_at.
        String sql = "SELECT h.id, h.reservation_id, h.from_status, h.to_status, h.actor_id,"
                + " u.full_name AS actor_name, h.note, h.changed_at"
                + " FROM reservation_history h LEFT JOIN app_user u ON u.id = h.actor_id"
                + " WHERE h.reservation_id = ? ORDER BY h.changed_at, h.id";
        List<ReservationHistoryEntry> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationHistoryEntry e = new ReservationHistoryEntry();
                    e.setId(rs.getLong("id"));
                    e.setReservationId(rs.getLong("reservation_id"));
                    String from = rs.getString("from_status");
                    e.setFromStatus(from == null ? null : ReservationStatus.valueOf(from));
                    e.setToStatus(ReservationStatus.valueOf(rs.getString("to_status")));
                    long actor = rs.getLong("actor_id");
                    e.setActorId(rs.wasNull() ? null : actor);
                    e.setActorName(rs.getString("actor_name"));
                    e.setNote(rs.getString("note"));
                    e.setChangedAt(rs.getObject("changed_at", LocalDateTime.class));
                    out.add(e);
                }
            }
        }
        return out;
    }
}
