package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.StatisticsDao;
import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.UtilizationRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC implementation of {@link StatisticsDao}. Definitions (subject S2, V.7):
 * <ul>
 *   <li>reserved hours = sum of durations of APPROVED and COMPLETED reservations whose start date is in the period;</li>
 *   <li>open hours = days in the period x (close - open) of the resource, system defaults when it has none;</li>
 *   <li>utilization = reserved / open x 100, rounded to one decimal, 0 when open hours is 0.</li>
 * </ul>
 * The database adds up; the percentages are computed here in Java so they are easy to read and test.
 */
public class JdbcStatisticsDao implements StatisticsDao {

    /** Statuses that count as "used" time. */
    private static final String USED = "('APPROVED','COMPLETED')";

    public JdbcStatisticsDao() {
    }

    @Override
    public List<UtilizationRow> utilization(Connection c, Integer departmentId, LocalDate from, LocalDate toInclusive,
                                            LocalTime defaultOpen, LocalTime defaultClose) throws SQLException {
        String sql = "SELECT r.id, r.name, r.type, r.open_time, r.close_time, count(res.id) AS cnt,"
                + " COALESCE(SUM(EXTRACT(EPOCH FROM (res.end_at - res.start_at))), 0) / 3600.0 AS hours"
                + " FROM resource r"
                + " LEFT JOIN reservation res ON res.resource_id = r.id AND res.status IN " + USED
                + "   AND res.start_at >= ? AND res.start_at < ?"
                + " WHERE (?::int IS NULL OR r.department_id = ?)"
                + " GROUP BY r.id, r.name, r.type, r.open_time, r.close_time";
        long days = ChronoUnit.DAYS.between(from, toInclusive) + 1;
        List<UtilizationRow> rows = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from.atStartOfDay());
            ps.setObject(2, toInclusive.plusDays(1).atStartOfDay());
            ps.setObject(3, departmentId);
            ps.setObject(4, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalTime open = rs.getObject("open_time", LocalTime.class);
                    LocalTime close = rs.getObject("close_time", LocalTime.class);
                    if (open == null || close == null) {
                        open = defaultOpen;
                        close = defaultClose;
                    }
                    double openHours = days * Duration.between(open, close).toMinutes() / 60.0;
                    double reserved = rs.getDouble("hours");

                    UtilizationRow row = new UtilizationRow();
                    row.setResourceId(rs.getLong("id"));
                    row.setResourceName(rs.getString("name"));
                    row.setResourceType(ResourceType.valueOf(rs.getString("type")));
                    row.setReservationCount(rs.getLong("cnt"));
                    row.setReservedHours(reserved);
                    row.setOpenHours(openHours);
                    row.setUtilizationPercent(openHours <= 0 ? 0 : round1(reserved / openHours * 100));
                    rows.add(row);
                }
            }
        }
        rows.sort(Comparator.comparingDouble(UtilizationRow::getUtilizationPercent).reversed()
                .thenComparing(UtilizationRow::getResourceName, String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    @Override
    public ReservationStats reservationStats(Connection c, Integer departmentId, LocalDate from, LocalDate toInclusive)
            throws SQLException {
        String sql = "SELECT res.status, count(*) AS cnt,"
                + " COALESCE(SUM(EXTRACT(EPOCH FROM (res.end_at - res.start_at))), 0) / 3600.0 AS hours"
                + " FROM reservation res JOIN resource r ON r.id = res.resource_id"
                + " WHERE res.start_at >= ? AND res.start_at < ? AND (?::int IS NULL OR r.department_id = ?)"
                + " GROUP BY res.status";
        Map<ReservationStatus, Long> counts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            counts.put(s, 0L);                              // every status present, 0 if none
        }
        double usedHours = 0;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from.atStartOfDay());
            ps.setObject(2, toInclusive.plusDays(1).atStartOfDay());
            ps.setObject(3, departmentId);
            ps.setObject(4, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationStatus s = ReservationStatus.valueOf(rs.getString("status"));
                    counts.put(s, rs.getLong("cnt"));
                    if (s == ReservationStatus.APPROVED || s == ReservationStatus.COMPLETED) {
                        usedHours += rs.getDouble("hours");
                    }
                }
            }
        }
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        long used = counts.get(ReservationStatus.APPROVED) + counts.get(ReservationStatus.COMPLETED);
        long decided = used + counts.get(ReservationStatus.REJECTED);

        ReservationStats stats = new ReservationStats();
        stats.setCountsByStatus(counts);
        stats.setTotal(total);
        stats.setApprovalRate(decided == 0 ? 0 : round1(used * 100.0 / decided));
        stats.setAverageDurationHours(used == 0 ? 0 : round1(usedHours / used));
        return stats;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
