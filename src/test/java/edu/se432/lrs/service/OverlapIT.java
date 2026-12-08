package edu.se432.lrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.model.MaintenanceStatus;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.Verdict;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Course testing item: prevention of overlapping reservations. Existing booking: 10:00-12:00 tomorrow. */
class OverlapIT {

    private static final int DEPT = 1;

    private final Tx tx = TestDb.tx();
    private ReservationService service;
    private long room;
    private SessionUser first;
    private SessionUser second;
    private SessionUser labAdmin;
    private LocalDate tomorrow;
    private Reservation existing;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = new ReservationServiceImpl(tx, new JdbcReservationDao(), new JdbcReservationHistoryDao(),
                new JdbcResourceDao(), new JdbcMaintenanceDao(), new JdbcTrainingDao(),
                new SettingsServiceImpl(tx, new JdbcSettingsDao()));
        room = TestDb.resource(ResourceType.MEETING_ROOM, DEPT);
        first = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        second = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        tomorrow = LocalDate.now().plusDays(1);
        existing = service.create(first, request(tomorrow, "10:00", "12:00"));
    }

    @ParameterizedTest(name = "{2}: {0}-{1} is refused")
    @CsvSource({
        "10:00, 12:00, identical",
        "11:00, 13:00, overlaps the end",
        "09:00, 11:00, overlaps the start",
        "09:00, 13:00, contains it",
        "10:30, 11:30, is contained"
    })
    void overlappingRangesAreRefused(String start, String end, String kind) {
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.create(second, request(tomorrow, start, end)));
        assertEquals("OVERLAP", e.getCode());
        assertEquals("Already reserved at that time", e.getMessage());
    }

    @Test
    void adjacentRangesAreAllowed() {
        service.create(second, request(tomorrow, "12:00", "13:00"));
        service.create(second, request(tomorrow, "09:00", "10:00"));
        // The example of the subject, on a fresh hour: 14:00-15:00 then 15:00-16:00.
        service.create(first, request(tomorrow, "14:00", "15:00"));
        service.create(second, request(tomorrow, "15:00", "16:00"));
    }

    @Test
    void rejectedReservationsDoNotBlock() {
        service.reject(labAdmin, existing.getId(), existing.getVersion(), "Room needed for an exam");
        Reservation r = service.create(second, request(tomorrow, "10:00", "12:00"));
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    @Test
    void cancelledReservationsDoNotBlock() {
        service.cancelByUser(first, existing.getId());
        Reservation r = service.create(second, request(tomorrow, "10:30", "11:30"));
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    @Test
    void approvedReservationsStillBlock() {
        service.approve(labAdmin, existing.getId(), existing.getVersion());
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.create(second, request(tomorrow, "11:00", "11:30")));
        assertEquals("OVERLAP", e.getCode());
    }

    @Test
    void rangeInsideScheduledMaintenanceIsRefused() {
        MaintenanceWindow m = new MaintenanceWindow();
        m.setResourceId(room);
        m.setStartAt(tomorrow.atTime(14, 0));
        m.setEndAt(tomorrow.atTime(16, 0));
        m.setReason("Projector replacement");
        m.setStatus(MaintenanceStatus.SCHEDULED);
        tx.inTransaction(c -> new JdbcMaintenanceDao().insert(c, m));

        ConflictException e = assertThrows(ConflictException.class,
                () -> service.create(second, request(tomorrow, "14:30", "15:00")));
        assertEquals("MAINTENANCE", e.getCode());
        assertEquals(Verdict.MAINTENANCE.getLabel(), e.getMessage());

        service.create(second, request(tomorrow, "16:00", "17:00"));     // right after it is fine
    }

    @Test
    void outsideOperatingHoursIsARuleConflict() {
        assertRule(Verdict.OUTSIDE_HOURS, request(tomorrow, "07:00", "08:30"));
        assertRule(Verdict.OUTSIDE_HOURS, request(tomorrow, "19:30", "20:15"));
    }

    @Test
    void longerThanTheMaximumIsARuleConflict() {
        assertRule(Verdict.TOO_LONG, request(tomorrow, "13:00", "17:15"));   // 255 > 240 minutes
    }

    @Test
    void tooFarAheadIsARuleConflict() {
        assertRule(Verdict.TOO_FAR_AHEAD, request(LocalDate.now().plusDays(31), "10:00", "11:00"));
    }

    @Test
    void offGridTimesAreARuleConflict() {
        assertRule(Verdict.OFF_GRID, request(tomorrow, "13:10", "14:00"));
    }

    // ------------------------------------------------------------------ helpers

    private void assertRule(Verdict expected, ReservationRequest req) {
        ConflictException e = assertThrows(ConflictException.class, () -> service.create(second, req));
        assertEquals("RULE", e.getCode());
        assertEquals(expected.getLabel(), e.getMessage());
    }

    private ReservationRequest request(LocalDate date, String start, String end) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(room);
        req.setDate(date);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        req.setPurposeType(PurposeType.COURSEWORK);
        req.setPurpose("Group project meeting");
        return req;
    }
}
