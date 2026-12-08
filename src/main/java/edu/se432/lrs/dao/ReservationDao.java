package edu.se432.lrs.dao;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.TimeSlot;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Table reservation (owner S4). Methods marked "used by" are relied on by another slice. */
public interface ReservationDao {

    /** Inserts with status PENDING and version 0, returns the new id. Raises SQLSTATE 23P01 on overlap. */
    long insert(Connection c, Reservation r) throws SQLException;

    Optional<Reservation> findById(Connection c, long id) throws SQLException;

    /** Same as findById but locks the row (SELECT ... FOR UPDATE). */
    Optional<Reservation> lockById(Connection c, long id) throws SQLException;

    /** Sets status (and rejection reason), version+1. Returns false if the version differs. */
    boolean updateStatus(Connection c, long id, int expectedVersion,
                         ReservationStatus newStatus, String rejectionReason) throws SQLException;

    Page<Reservation> findByUser(Connection c, long userId, ReservationFilter f, int size) throws SQLException;

    /** null departmentId = all departments. */
    Page<Reservation> findForManagement(Connection c, Integer departmentId, ReservationFilter f, int size)
            throws SQLException;

    Page<Reservation> findByResource(Connection c, long resourceId, int page, int size) throws SQLException;

    /** Used by S3: PENDING and APPROVED reservations of the resource overlapping [from, to). */
    List<TimeSlot> findActiveSlots(Connection c, long resourceId, LocalDateTime from, LocalDateTime to)
            throws SQLException;

    /** Used by S3: number of PENDING/APPROVED reservations overlapping [start, end). */
    int countActiveOverlapping(Connection c, long resourceId, LocalDateTime start, LocalDateTime end)
            throws SQLException;

    /** Used by S2: number of PENDING/APPROVED reservations of the resource that end after now. */
    int countActiveFuture(Connection c, long resourceId, LocalDateTime now) throws SQLException;
}
