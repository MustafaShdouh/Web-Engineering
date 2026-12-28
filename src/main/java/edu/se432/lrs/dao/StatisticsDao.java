package edu.se432.lrs.dao;

import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.UtilizationRow;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Reservation statistics and resource utilization (owner S2). {@code departmentId} null = all. */
public interface StatisticsDao {

    List<UtilizationRow> utilization(Connection c, Integer departmentId, LocalDate from, LocalDate toInclusive,
                                     LocalTime defaultOpen, LocalTime defaultClose) throws SQLException;

    ReservationStats reservationStats(Connection c, Integer departmentId, LocalDate from, LocalDate toInclusive)
            throws SQLException;
}
