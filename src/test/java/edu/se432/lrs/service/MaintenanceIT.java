package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.MaintenanceStatus;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.impl.MaintenanceServiceImpl;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaintenanceIT {

    private final Tx tx = TestDb.tx();
    private MaintenanceService maintenance;
    private ReservationService reservations;

    private int deptA;
    private int deptB;
    private long room;
    private SessionUser student;
    private SessionUser labAdminA;
    private SessionUser labAdminB;
    private SessionUser sysAdmin;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() throws SQLException {
        TestDb.reset();
        loadTwoDepartments();

        JdbcResourceDao resourceDao = new JdbcResourceDao();
        JdbcReservationDao reservationDao = new JdbcReservationDao();
        JdbcMaintenanceDao maintenanceDao = new JdbcMaintenanceDao();
        SettingsService settings = new SettingsServiceImpl(tx, new JdbcSettingsDao());

        maintenance = new MaintenanceServiceImpl(tx, maintenanceDao, resourceDao, reservationDao);
        reservations = new ReservationServiceImpl(
                tx, reservationDao, new JdbcReservationHistoryDao(),
                resourceDao, maintenanceDao, new JdbcTrainingDao(), settings
        );

        room = TestDb.resource(ResourceType.MEETING_ROOM, deptA);
        student = TestDb.session(TestDb.user(Role.STUDENT, deptA));
        labAdminA = TestDb.session(TestDb.labAdmin(deptA));
        labAdminB = TestDb.session(TestDb.labAdmin(deptB));
        sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, deptA));
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void scheduleAndListReturnScheduledWindowForAuthorizedManagers() {
        MaintenanceWindow created = maintenance.schedule(
                labAdminA, room, tomorrow.atTime(10, 0), tomorrow.atTime(12, 0), "Sensor calibration"
        );
        assertEquals(MaintenanceStatus.SCHEDULED, created.getStatus());
        assertEquals("Sensor calibration", created.getReason());

        List<MaintenanceWindow> forLabAdmin = maintenance.listForResource(labAdminA, room, false);
        assertEquals(1, forLabAdmin.size());
        assertEquals(created.getId(), forLabAdmin.get(0).getId());

        List<MaintenanceWindow> forSysAdmin = maintenance.listForResource(sysAdmin, room, false);
        assertEquals(1, forSysAdmin.size());
    }

    @Test
    void scheduleOverActiveReservationsThrowsReservationsExistWithCount() {
        reservations.create(student, request(tomorrow, "10:00", "11:00"));
        ConflictException one = assertThrows(ConflictException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(9, 0), tomorrow.atTime(12, 0), "Deep clean")
        );
        assertEquals("RESERVATIONS_EXIST", one.getCode());
        assertEquals("1 active reservation(s) overlap this window. Cancel them first.", one.getMessage());

        Reservation second = reservations.create(student, request(tomorrow, "11:00", "12:00"));
        reservations.approve(labAdminA, second.getId(), second.getVersion());

        ConflictException two = assertThrows(ConflictException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(9, 0), tomorrow.atTime(13, 0), "Deep clean")
        );
        assertEquals("RESERVATIONS_EXIST", two.getCode());
        assertEquals("2 active reservation(s) overlap this window. Cancel them first.", two.getMessage());
    }

    @Test
    void scheduleRejectsOverlappingMaintenanceAndAllowsAdjacentAndMultiDay() {
        maintenance.schedule(labAdminA, room, tomorrow.atTime(10, 0), tomorrow.atTime(12, 0), "Panel check");

        ConflictException overlap = assertThrows(ConflictException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(11, 0), tomorrow.atTime(13, 0), "Overlap check")
        );
        assertEquals("OVERLAP", overlap.getCode());

        // Adjacent before and after succeed
        maintenance.schedule(labAdminA, room, tomorrow.atTime(8, 0), tomorrow.atTime(10, 0), "Before window");
        maintenance.schedule(labAdminA, room, tomorrow.atTime(12, 0), tomorrow.atTime(14, 0), "After window");

        // Multi-day maintenance window succeeds
        MaintenanceWindow multiDay = maintenance.schedule(
                labAdminA, room, tomorrow.atTime(22, 0), tomorrow.plusDays(1).atTime(6, 0), "Overnight overhaul"
        );
        assertEquals(MaintenanceStatus.SCHEDULED, multiDay.getStatus());
    }

    @Test
    void cancelPreventsDoubleCancelAndUnblocksRescheduleAndReservations() {
        MaintenanceWindow w = maintenance.schedule(
                labAdminA, room, tomorrow.atTime(14, 0), tomorrow.atTime(16, 0), "Projector bulb swap"
        );

        ConflictException blocked = assertThrows(ConflictException.class, () ->
                reservations.create(student, request(tomorrow, "14:30", "15:30"))
        );
        assertEquals("MAINTENANCE", blocked.getCode());

        maintenance.cancel(labAdminA, w.getId());

        ConflictException doubleCancel = assertThrows(ConflictException.class, () ->
                maintenance.cancel(labAdminA, w.getId())
        );
        assertEquals("INVALID_STATE", doubleCancel.getCode());

        // Slot is free for rescheduling maintenance
        MaintenanceWindow rescheduled = maintenance.schedule(
                labAdminA, room, tomorrow.atTime(14, 0), tomorrow.atTime(16, 0), "Rescheduled swap"
        );
        assertEquals(MaintenanceStatus.SCHEDULED, rescheduled.getStatus());

        // Cancelling again unblocks student reservation creation
        maintenance.cancel(labAdminA, rescheduled.getId());
        Reservation res = reservations.create(student, request(tomorrow, "14:30", "15:30"));
        assertTrue(res.getId() > 0);
    }

    @Test
    void crossDepartmentLabAdminGetsNotFoundForAllOperations() {
        MaintenanceWindow w = maintenance.schedule(
                labAdminA, room, tomorrow.atTime(10, 0), tomorrow.atTime(11, 0), "Authorized window"
        );

        assertThrows(NotFoundException.class, () ->
                maintenance.schedule(labAdminB, room, tomorrow.atTime(15, 0), tomorrow.atTime(16, 0), "Unauthorized")
        );
        assertThrows(NotFoundException.class, () -> maintenance.cancel(labAdminB, w.getId()));
        assertThrows(NotFoundException.class, () -> maintenance.listForResource(labAdminB, room, false));
    }

    @Test
    void validationRejectsBadGridPastInvertedRangeAndShortReason() {
        assertThrows(ValidationException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(10, 10), tomorrow.atTime(11, 0), "Bad grid")
        );
        assertThrows(ValidationException.class, () ->
                maintenance.schedule(labAdminA, room,
                        LocalDate.now().minusDays(1).atTime(10, 0),
                        LocalDate.now().minusDays(1).atTime(11, 0),
                        "In the past")
        );
        assertThrows(ValidationException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(12, 0), tomorrow.atTime(11, 0), "Inverted")
        );
        assertThrows(ValidationException.class, () ->
                maintenance.schedule(labAdminA, room, tomorrow.atTime(10, 0), tomorrow.atTime(11, 0), "ab")
        );
    }

    // ------------------------------------------------------------------ helpers

    private void loadTwoDepartments() throws SQLException {
        String sql = "SELECT id FROM department ORDER BY id LIMIT 2";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("seed.sql must contain at least two departments");
            }
            deptA = rs.getInt("id");
            if (!rs.next()) {
                throw new IllegalStateException("seed.sql must contain at least two departments");
            }
            deptB = rs.getInt("id");
        }
    }

    private ReservationRequest request(LocalDate date, String start, String end) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(room);
        req.setDate(date);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        req.setPurposeType(PurposeType.COURSEWORK);
        req.setPurpose("Lab work");
        return req;
    }
}