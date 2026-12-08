package edu.se432.lrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Course testing item: successful reservation and cancellation. */
class ReservationServiceIT {

    private static final int DEPT = 1;                       // Computer Engineering, faculty Engineering

    private final Tx tx = TestDb.tx();
    private ReservationService service;
    private long lab;
    private SessionUser student;
    private SessionUser otherStudent;
    private SessionUser faculty;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = new ReservationServiceImpl(tx, new JdbcReservationDao(), new JdbcReservationHistoryDao(),
                new JdbcResourceDao(), new JdbcMaintenanceDao(), new JdbcTrainingDao(),
                new SettingsServiceImpl(tx, new JdbcSettingsDao()));
        lab = TestDb.resource(ResourceType.LABORATORY, DEPT);
        student = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        otherStudent = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        faculty = TestDb.session(TestDb.user(Role.FACULTY, DEPT));
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void createStoresPendingReservationWithOneHistoryRow() {
        Reservation r = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));

        assertEquals(ReservationStatus.PENDING, r.getStatus());
        assertEquals(0, r.getVersion());
        assertEquals(student.getId(), r.getUserId());
        assertEquals(tomorrow.atTime(10, 0), r.getStartAt());
        assertEquals(tomorrow.atTime(11, 0), r.getEndAt());

        List<ReservationHistoryEntry> h = service.history(student, r.getId());
        assertEquals(1, h.size());
        assertNull(h.get(0).getFromStatus());
        assertEquals(ReservationStatus.PENDING, h.get(0).getToStatus());
        assertEquals(student.getId(), h.get(0).getActorId());
    }

    @Test
    void ownerCancelsBeforeStartAndTheSlotIsFreeAgain() {
        Reservation r = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));

        service.cancelByUser(student, r.getId());

        Reservation cancelled = service.getForUser(student, r.getId());
        assertEquals(ReservationStatus.CANCELLED, cancelled.getStatus());
        List<ReservationHistoryEntry> h = service.history(student, r.getId());
        assertEquals(2, h.size());
        assertEquals(ReservationStatus.PENDING, h.get(1).getFromStatus());
        assertEquals(ReservationStatus.CANCELLED, h.get(1).getToStatus());
        assertEquals("Cancelled by user", h.get(1).getNote());

        Reservation again = service.create(otherStudent, request("10:00", "11:00", PurposeType.RESEARCH));
        assertEquals(ReservationStatus.PENDING, again.getStatus());
    }

    @Test
    void cancelAfterStartIsInvalidState() {
        Reservation r = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));
        moveToStartedNow(r.getId());

        ConflictException e = assertThrows(ConflictException.class, () -> service.cancelByUser(student, r.getId()));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void cancellingAnAlreadyCancelledReservationIsInvalidState() {
        Reservation r = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));
        service.cancelByUser(student, r.getId());

        ConflictException e = assertThrows(ConflictException.class, () -> service.cancelByUser(student, r.getId()));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void anotherUserCannotCancelOrSeeTheReservation() {
        Reservation r = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));

        assertThrows(NotFoundException.class, () -> service.cancelByUser(otherStudent, r.getId()));
        assertThrows(NotFoundException.class, () -> service.getForUser(otherStudent, r.getId()));
        assertThrows(NotFoundException.class, () -> service.history(otherStudent, r.getId()));
        assertEquals(ReservationStatus.PENDING, service.getForUser(student, r.getId()).getStatus());
    }

    @Test
    void purposeTypeDependsOnRole() {
        ValidationException s = assertThrows(ValidationException.class,
                () -> service.create(student, request("10:00", "11:00", PurposeType.TEACHING)));
        assertTrue(s.getFieldErrors().containsKey("purposeType"));

        ValidationException f = assertThrows(ValidationException.class,
                () -> service.create(faculty, request("10:00", "11:00", PurposeType.COURSEWORK)));
        assertTrue(f.getFieldErrors().containsKey("purposeType"));

        service.create(student, request("10:00", "11:00", PurposeType.RESEARCH));
        service.create(faculty, request("11:00", "12:00", PurposeType.TEACHING));
        service.create(faculty, request("12:00", "13:00", PurposeType.RESEARCH));
        service.create(student, request("13:00", "14:00", PurposeType.COURSEWORK));
    }

    @Test
    void missingAndInvalidFieldsAreReportedByFieldName() {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(lab);
        req.setPurpose("x");
        ValidationException e = assertThrows(ValidationException.class, () -> service.create(student, req));
        assertTrue(e.getFieldErrors().keySet().containsAll(
                List.of("date", "startTime", "endTime", "purposeType", "purpose")));
    }

    @Test
    void labAdminAndSysAdminCannotReserve() {
        SessionUser labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        SessionUser sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, DEPT));

        assertThrows(ForbiddenException.class,
                () -> service.create(labAdmin, request("10:00", "11:00", PurposeType.RESEARCH)));
        assertThrows(ForbiddenException.class,
                () -> service.create(sysAdmin, request("10:00", "11:00", PurposeType.RESEARCH)));
    }

    @Test
    void unknownResourceIsNotFound() {
        ReservationRequest req = request("10:00", "11:00", PurposeType.COURSEWORK);
        req.setResourceId(999_999);
        assertThrows(NotFoundException.class, () -> service.create(student, req));
    }

    @Test
    void myReservationsSplitIntoUpcomingAndHistory() {
        Reservation upcoming = service.create(student, request("10:00", "11:00", PurposeType.COURSEWORK));
        Reservation cancelled = service.create(student, request("12:00", "13:00", PurposeType.COURSEWORK));
        service.cancelByUser(student, cancelled.getId());

        ReservationFilter up = new ReservationFilter();
        up.setUpcomingOnly(true);
        List<Reservation> ups = service.listMine(student, up).getItems();
        assertEquals(1, ups.size());
        assertEquals(upcoming.getId(), ups.get(0).getId());

        ReservationFilter past = new ReservationFilter();
        past.setPastOnly(true);
        List<Reservation> hist = service.listMine(student, past).getItems();
        assertEquals(1, hist.size());
        assertEquals(cancelled.getId(), hist.get(0).getId());

        assertEquals(0, service.listMine(otherStudent, new ReservationFilter()).getTotal());
    }

    // ------------------------------------------------------------------ helpers

    private ReservationRequest request(String start, String end, PurposeType type) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(lab);
        req.setDate(tomorrow);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        req.setPurposeType(type);
        req.setPurpose("Lab session for SE432");
        return req;
    }

    /** The service refuses past times, so the test moves the reservation to "started an hour ago". */
    private static void moveToStartedNow(long reservationId) {
        String sql = "UPDATE reservation SET start_at = date_trunc('minute', LOCALTIMESTAMP) - interval '1 hour',"
                + " end_at = date_trunc('minute', LOCALTIMESTAMP) + interval '1 hour' WHERE id = ?";
        try (Connection c = TestDb.dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, reservationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
