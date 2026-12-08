package edu.se432.lrs.dao;

import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.TimeSlot;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MaintenanceDao {
    long insert(Connection c, MaintenanceWindow m) throws SQLException;

    boolean cancel(Connection c, long id) throws SQLException;

    Optional<MaintenanceWindow> findById(Connection c, long id) throws SQLException;

    List<MaintenanceWindow> findByResource(Connection c, long resourceId, boolean includePast) throws SQLException;

    boolean existsOverlapping(Connection c, long resourceId, LocalDateTime start, LocalDateTime end) throws SQLException;

    List<TimeSlot> findSlots(Connection c, long resourceId, LocalDateTime from, LocalDateTime to) throws SQLException;
}