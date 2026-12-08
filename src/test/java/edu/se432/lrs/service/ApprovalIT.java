package edu.se432.lrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.DataAccessException;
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

/** Approval workflow: state machine, reasons, versions, scope and history in the same transaction. */
class ApprovalIT {

    private static final int DEPT = 1;
    private static final int OTHER_DEPT = 3;

    private final Tx tx = TestDb.tx();
    private ReservationService service;
    private long lab;
    private SessionUser student;
    private SessionUser labAdmin;
    private SessionUser otherLabAdmin;
    private SessionUser sysAdmin;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = serviceWith(new JdbcReservationHistoryDao());
        lab = TestDb.resource(ResourceType.LABORATORY, DEPT);
        student = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        otherLabAdmin = TestDb.session(TestDb.labAdmin(OTHER_DEPT));
        sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, DEPT));
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void approveMovesPendingToApproved() {
        Reservation r = book("10:00", "11:00");
        service.approve(labAdmin, r.getId(), 0);

        Reservation after = service.getForUser(student, r.getId());
        assertEquals(ReservationStatus.APPROVED, after.getStatus());
        assertEquals(1, after.getVersion());
        assertTransitions(r.getId(), labAdmin.getId(), null, ReservationStatus.PENDING, ReservationStatus.APPROVED);
    }

    @Test
    void approvingTwiceIsInvalidState() {
        Reservation r = book("10:00", "11:00");
        service.approve(labAdmin, r.getId(), 0);
        ConflictException e = assertThrows(ConflictException.class, () -> service.approve(labAdmin, r.getId(), 1));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void approvingAfterStartIsInvalidState() {
        Reservation r = book("10:00", "11:00");
        moveIntoPast(r.getId(), true);
        ConflictException e = assertThrows(ConflictException.class, () -> service.approve(labAdmin, r.getId(), 0));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void rejectRequiresAReasonAndStoresIt() {
        Reservation r = book("10:00", "11:00");

        ValidationException v = assertThrows(ValidationException.class,
                () -> service.reject(labAdmin, r.getId(), 0, "  "));
        assertTrue(v.getFieldErrors().containsKey("reason"));
        assertThrows(ValidationException.class, () -> service.reject(labAdmin, r.getId(), 0, "no"));
        assertThrows(ValidationException.class, () -> service.reject(labAdmin, r.getId(), 0, "x".repeat(501)));

        service.reject(labAdmin, r.getId(), 0, "Lab closed for an exam");
        Reservation after = service.getForUser(student, r.getId());
        assertEquals(ReservationStatus.REJECTED, after.getStatus());
        assertEquals("Lab closed for an exam", after.getRejectionReason());
        List<ReservationHistoryEntry> h = service.history(student, r.getId());
        assertEquals("Lab closed for an exam", h.get(1).getNote());
        assertTransitions(r.getId(), labAdmin.getId(), null, ReservationStatus.PENDING, ReservationStatus.REJECTED);
    }

    @Test
    void completeOnlyAfterTheEnd() {
        Reservation r = book("10:00", "11:00");
        service.approve(labAdmin, r.getId(), 0);

        ConflictException early = assertThrows(ConflictException.class,
                () -> service.complete(labAdmin, r.getId(), 1));
        assertEquals("INVALID_STATE", early.getCode());

        moveIntoPast(r.getId(), false);
        service.complete(labAdmin, r.getId(), 1);
        assertEquals(ReservationStatus.COMPLETED, service.getForUser(student, r.getId()).getStatus());
        assertTransitions(r.getId(), labAdmin.getId(), null,
                ReservationStatus.PENDING, ReservationStatus.APPROVED, ReservationStatus.COMPLETED);
    }

    @Test
    void completingAPendingReservationIsInvalidState() {
        Reservation r = book("10:00", "11:00");
        moveIntoPast(r.getId(), false);
        ConflictException e = assertThrows(ConflictException.class, () -> service.complete(labAdmin, r.getId(), 0));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void adminCancelRequiresAReasonAndIsRecorded() {
        Reservation r = book("10:00", "11:00");
        service.approve(sysAdmin, r.getId(), 0);

        assertThrows(ValidationException.class, () -> service.cancelByAdmin(labAdmin, r.getId(), 1, null));
        service.cancelByAdmin(labAdmin, r.getId(), 1, "Equipment failure");

        Reservation after = service.getForUser(student, r.getId());
        assertEquals(ReservationStatus.CANCELLED, after.getStatus());
        List<ReservationHistoryEntry> h = service.history(student, r.getId());
        assertEquals("Equipment failure", h.get(2).getNote());
        assertEquals(sysAdmin.getId(), h.get(1).getActorId());
        assertEquals(labAdmin.getId(), h.get(2).getActorId());
        assertTransitions(r.getId(), null, null,
                ReservationStatus.PENDING, ReservationStatus.APPROVED, ReservationStatus.CANCELLED);
    }

    @Test
    void adminCancelAfterTheEndIsInvalidState() {
        Reservation r = book("10:00", "11:00");
        service.approve(labAdmin, r.getId(), 0);
        moveIntoPast(r.getId(), false);
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.cancelByAdmin(labAdmin, r.getId(), 1, "Too late"));
        assertEquals("INVALID_STATE", e.getCode());
    }

    @Test
    void wrongVersionIsStale() {
        Reservation r = book("10:00", "11:00");
        ConflictException e = assertThrows(ConflictException.class, () -> service.approve(labAdmin, r.getId(), 7));
        assertEquals("STALE", e.getCode());
        assertEquals("This reservation was changed by someone else. Reload and try again.", e.getMessage());
    }

    @Test
    void twoAdminTabsSecondActionIsStale() {
        Reservation r = book("10:00", "11:00");
        int seenByBothTabs = r.getVersion();
        service.approve(labAdmin, r.getId(), seenByBothTabs);
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.reject(sysAdmin, r.getId(), seenByBothTabs, "Changed my mind"));
        assertEquals("STALE", e.getCode());
        assertEquals(ReservationStatus.APPROVED, service.getForUser(student, r.getId()).getStatus());
    }

    @Test
    void labAdminOfAnotherDepartmentGetsNotFound() {
        Reservation r = book("10:00", "11:00");

        assertThrows(NotFoundException.class, () -> service.approve(otherLabAdmin, r.getId(), 0));
        assertThrows(NotFoundException.class, () -> service.reject(otherLabAdmin, r.getId(), 0, "Not mine"));
        assertThrows(NotFoundException.class, () -> service.cancelByAdmin(otherLabAdmin, r.getId(), 0, "Not mine"));
        assertThrows(NotFoundException.class, () -> service.complete(otherLabAdmin, r.getId(), 0));
        assertThrows(NotFoundException.class, () -> service.getForUser(otherLabAdmin, r.getId()));
        assertThrows(NotFoundException.class, () -> service.listForResource(otherLabAdmin, lab, 1));
        assertEquals(0, service.listManaged(otherLabAdmin, new ReservationFilter()).getTotal());

        assertEquals(1, service.listManaged(labAdmin, new ReservationFilter()).getTotal());
        assertEquals(1, service.listManaged(sysAdmin, new ReservationFilter()).getTotal());
        assertEquals(1, service.listForResource(labAdmin, lab, 1).getTotal());
        assertEquals(ReservationStatus.PENDING, service.getForUser(labAdmin, r.getId()).getStatus());
    }

    @Test
    void studentCannotUseManagerActions() {
        Reservation r = book("10:00", "11:00");
        assertThrows(NotFoundException.class, () -> service.approve(student, r.getId(), 0));
    }

    @Test
    void failedHistoryInsertRollsBackTheStatusChange() {
        Reservation r = book("10:00", "11:00");
        JdbcReservationHistoryDao real = new JdbcReservationHistoryDao();
        ReservationHistoryDao failing = new ReservationHistoryDao() {
            @Override
            public void insert(Connection c, long reservationId, ReservationStatus from, ReservationStatus to,
                               Long actorId, String note) throws SQLException {
                throw new SQLException("history insert failed on purpose", "XX000");
            }

            @Override
            public List<ReservationHistoryEntry> findByReservation(Connection c, long reservationId)
                    throws SQLException {
                return real.findByReservation(c, reservationId);
            }
        };
        ReservationService broken = serviceWith(failing);

        assertThrows(DataAccessException.class, () -> broken.approve(labAdmin, r.getId(), 0));

        Reservation after = service.getForUser(student, r.getId());
        assertEquals(ReservationStatus.PENDING, after.getStatus());
        assertEquals(0, after.getVersion());
        assertEquals(1, service.history(student, r.getId()).size());
    }

    // ------------------------------------------------------------------ helpers

    private ReservationService serviceWith(ReservationHistoryDao historyDao) {
        return new ReservationServiceImpl(tx, new JdbcReservationDao(), historyDao,
                new JdbcResourceDao(), new JdbcMaintenanceDao(), new JdbcTrainingDao(),
                new SettingsServiceImpl(tx, new JdbcSettingsDao()));
    }

    private Reservation book(String start, String end) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(lab);
        req.setDate(tomorrow);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        req.setPurposeType(PurposeType.RESEARCH);
        req.setPurpose("Thesis experiments");
        return service.create(student, req);
    }

    /** History "to" statuses in order, first "from" is null; optionally checks the actor of the last entry. */
    private void assertTransitions(long id, Long lastActor, ReservationStatus firstFrom, ReservationStatus... to) {
        List<ReservationHistoryEntry> h = service.history(student, id);
        assertEquals(to.length, h.size());
        assertEquals(firstFrom, h.get(0).getFromStatus());
        for (int i = 0; i < to.length; i++) {
            assertEquals(to[i], h.get(i).getToStatus(), "entry " + i);
            if (i > 0) {
                assertEquals(to[i - 1], h.get(i).getFromStatus(), "entry " + i + " from");
            }
        }
        if (lastActor != null) {
            assertEquals(lastActor, h.get(h.size() - 1).getActorId());
        }
    }

    /** Moves a reservation into the past (the service never creates past ones). started=true: it is running now. */
    private static void moveIntoPast(long id, boolean started) {
        String sql = started
                ? "UPDATE reservation SET start_at = date_trunc('minute', LOCALTIMESTAMP) - interval '1 hour',"
                  + " end_at = date_trunc('minute', LOCALTIMESTAMP) + interval '1 hour' WHERE id = ?"
                : "UPDATE reservation SET start_at = date_trunc('minute', LOCALTIMESTAMP) - interval '3 hours',"
                  + " end_at = date_trunc('minute', LOCALTIMESTAMP) - interval '2 hours' WHERE id = ?";
        try (Connection c = TestDb.dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
