package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcStatisticsDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.UtilizationRow;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.service.impl.StatisticsServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Fixture with known numbers, period = 10 days:
 * lab (08:00-20:00, 12 h/day, open 120 h): APPROVED 2 h, COMPLETED 4 h, REJECTED 3 h, CANCELLED 1 h, PENDING 2 h.
 * room in another department (open 120 h): APPROVED 9 h.
 */
class StatisticsIT {

    private static final int DEPT = 1;
    private static final int OTHER_DEPT = 5;

    private final Tx tx = TestDb.tx();
    private StatisticsService service;
    private LocalDate from;
    private LocalDate to;
    private long lab;
    private long room;
    private SessionUser labAdmin;
    private SessionUser sysAdmin;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = new StatisticsServiceImpl(tx, new JdbcStatisticsDao(), new SettingsServiceImpl(tx, new JdbcSettingsDao()));
        labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, DEPT));
        long student = TestDb.user(Role.STUDENT, DEPT);
        lab = TestDb.resource(ResourceType.LABORATORY, DEPT);
        room = TestDb.resource(ResourceType.MEETING_ROOM, OTHER_DEPT);

        from = LocalDate.of(2027, 3, 1);
        to = from.plusDays(9);
        reservation(lab, student, "APPROVED", 1, 9, 11);
        reservation(lab, student, "COMPLETED", 2, 8, 12);
        reservation(lab, student, "REJECTED", 3, 9, 12);
        reservation(lab, student, "CANCELLED", 4, 9, 10);
        reservation(lab, student, "PENDING", 5, 9, 11);
        reservation(lab, student, "APPROVED", 20, 9, 18);       // outside the period: ignored
        reservation(room, student, "APPROVED", 1, 10, 19);
    }

    private void reservation(long resource, long user, String status, int day, int startHour, int endHour) {
        LocalDateTime start = from.plusDays(day - 1).atTime(startHour, 0);
        ResourceFixtures.exec("INSERT INTO reservation (resource_id, user_id, start_at, end_at, purpose_type, purpose,"
                + " status, rejection_reason) VALUES (?, ?, ?, ?, 'RESEARCH', 'Test', ?, ?)",
                resource, user, start, from.plusDays(day - 1).atTime(endHour, 0), status,
                "REJECTED".equals(status) ? "No room" : null);
    }

    @Test
    void utilizationOfLabAdminScope() {
        List<UtilizationRow> rows = service.utilization(labAdmin, from, to);

        assertEquals(1, rows.size());
        UtilizationRow r = rows.get(0);
        assertEquals(lab, r.getResourceId());
        assertEquals(2, r.getReservationCount());               // approved + completed
        assertEquals(6.0, r.getReservedHours(), 1e-9);          // 2 h + 4 h
        assertEquals(120.0, r.getOpenHours(), 1e-9);            // 10 days x 12 h
        assertEquals(5.0, r.getUtilizationPercent(), 1e-9);     // 6 / 120
    }

    @Test
    void utilizationOfSysAdminIsSortedByUtilizationDescending() {
        List<UtilizationRow> rows = service.utilization(sysAdmin, from, to);

        assertEquals(List.of(room, lab), rows.stream().map(UtilizationRow::getResourceId).toList());
        assertEquals(7.5, rows.get(0).getUtilizationPercent(), 1e-9);   // 9 / 120
        assertEquals(5.0, rows.get(1).getUtilizationPercent(), 1e-9);   // 6 / 120
    }

    @Test
    void reservationStatsOfLabAdminScope() {
        ReservationStats s = service.reservationStats(labAdmin, from, to);

        assertEquals(5, s.getTotal());
        assertEquals(1L, s.getCountsByStatus().get(ReservationStatus.APPROVED));
        assertEquals(1L, s.getCountsByStatus().get(ReservationStatus.COMPLETED));
        assertEquals(1L, s.getCountsByStatus().get(ReservationStatus.REJECTED));
        assertEquals(1L, s.getCountsByStatus().get(ReservationStatus.CANCELLED));
        assertEquals(1L, s.getCountsByStatus().get(ReservationStatus.PENDING));
        assertEquals(66.7, s.getApprovalRate(), 1e-9);          // 2 / (2 + 1)
        assertEquals(3.0, s.getAverageDurationHours(), 1e-9);   // (2 h + 4 h) / 2
    }

    @Test
    void emptyPeriodHasEveryStatusAtZero() {
        ReservationStats s = service.reservationStats(labAdmin, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertEquals(0, s.getTotal());
        assertEquals(ReservationStatus.values().length, s.getCountsByStatus().size());
        s.getCountsByStatus().values().forEach(v -> assertEquals(0L, v));
        assertEquals(0.0, s.getApprovalRate());
        assertEquals(0.0, s.getAverageDurationHours());
    }

    @Test
    void periodIsValidated() {
        assertThrows(ValidationException.class, () -> service.reservationStats(labAdmin, to, from));
        assertThrows(ValidationException.class,
                () -> service.utilization(labAdmin, from, from.plusDays(366)));
    }
}
