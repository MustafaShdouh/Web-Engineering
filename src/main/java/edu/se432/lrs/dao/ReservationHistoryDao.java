package edu.se432.lrs.dao;

import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Table reservation_history (owner S4): one row per status change, written in the same transaction. */
public interface ReservationHistoryDao {

    void insert(Connection c, long reservationId, ReservationStatus from, ReservationStatus to,
                Long actorId, String note) throws SQLException;

    /** Oldest first. */
    List<ReservationHistoryEntry> findByReservation(Connection c, long reservationId) throws SQLException;
}
