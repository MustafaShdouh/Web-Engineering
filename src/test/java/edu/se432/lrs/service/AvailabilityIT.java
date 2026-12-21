package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SlotKind;
import edu.se432.lrs.model.TimeSlot;
import edu.se432.lrs.model.Verdict;
import edu.se432.lrs.service.impl.AvailabilityServiceImpl;
import edu.se432.lrs.service.impl.MaintenanceServiceImpl;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityIT {

    private static final int DEPT = 1;

    private final Tx tx = TestDb.tx();
    private ReservationService reservations;
    private MaintenanceService maintenance;
    private AvailabilityService availability;
    private long room;
    private SessionUser alice;
    private SessionUser bob;
    private SessionUser labAdmin;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        SettingsService settings = new SettingsServiceImpl(tx, new JdbcSettingsDao());
        JdbcResourceDao resourceDao = new JdbcResourceDao();
        JdbcReservationDao reservationDao = new JdbcReservationDao();
        JdbcMaintenanceDao maintenanceDao = new JdbcMaintenanceDao();
        JdbcTrainingDao trainingDao = new JdbcTrainingDao();

        reservations = new ReservationServiceImpl(
                tx, reservationDao, new JdbcReservationHistoryDao(),
                resourceDao, maintenanceDao, trainingDao, settings
        );
        maintenance = new MaintenanceServiceImpl(tx, maintenanceDao, resourceDao, reservationDao);
        availability = new AvailabilityServiceImpl(
                tx, resourceDao, reservationDao, maintenanceDao, trainingDao, settings
        );

        room = TestDb.resource(ResourceType.MEETING_ROOM, DEPT);
        alice = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        bob = TestDb.session(TestDb.user(Role.STUDENT, DEPT));
        labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void checkReturnsExpectedVerdictsForFreeOverlapMaintenanceAndOutsideHours() {
        reservations.create(alice, request(tomorrow, "10:00", "12:00"));
        maintenance.schedule(labAdmin, room, tomorrow.atTime(14, 0), tomorrow.atTime(16, 0), "AV calibration");

        // Free and adjacent slots
        AvailabilityResult okBefore = availability.check(bob, room, tomorrow.atTime(8, 0), tomorrow.atTime(10, 0));
        assertTrue(okBefore.isAvailable());
        assertEquals(Verdict.OK, okBefore.getVerdict());

        AvailabilityResult okAfter = availability.check(bob, room, tomorrow.atTime(12, 0), tomorrow.atTime(14, 0));
        assertTrue(okAfter.isAvailable());
        assertEquals(Verdict.OK, okAfter.getVerdict());

        // Overlaps reservation
        AvailabilityResult overlap = availability.check(bob, room, tomorrow.atTime(11, 0), tomorrow.atTime(13, 0));
        assertFalse(overlap.isAvailable());
        assertEquals(Verdict.OVERLAP, overlap.getVerdict());

        // Overlaps maintenance
        AvailabilityResult maint = availability.check(bob, room, tomorrow.atTime(15, 0), tomorrow.atTime(16, 30));
        assertFalse(maint.isAvailable());
        assertEquals(Verdict.MAINTENANCE, maint.getVerdict());

        // Outside operating hours (08:00-20:00 on TestDb resource)
        AvailabilityResult outside = availability.check(bob, room, tomorrow.atTime(7, 0), tomorrow.atTime(8, 30));
        assertFalse(outside.isAvailable());
        assertEquals(Verdict.OUTSIDE_HOURS, outside.getVerdict());
    }

    @Test
    void slotsRedactOtherUsersDetailsForStudentsAndKeepThemForManagers() {
        Reservation pendingRes = reservations.create(alice, request(tomorrow, "09:00", "10:00"));
        Reservation approvedRes = reservations.create(bob, request(tomorrow, "11:00", "12:00"));
        reservations.approve(labAdmin, approvedRes.getId(), approvedRes.getVersion());
        maintenance.schedule(labAdmin, room, tomorrow.atTime(14, 0), tomorrow.atTime(15, 0), "Firmware update");

        // Alice sees her own PENDING as MINE, Bob's APPROVED as redacted BOOKED, and maintenance label
        List<TimeSlot> aliceSlots = availability.slots(alice, room, tomorrow, 1);
        assertEquals(3, aliceSlots.size());

        TimeSlot aliceOwn = aliceSlots.get(0);
        assertEquals(SlotKind.MINE, aliceOwn.getKind());
        assertEquals("My reservation (Pending Approval)", aliceOwn.getLabel());
        assertEquals(pendingRes.getId(), aliceOwn.getReservationId());

        TimeSlot bobFromAlice = aliceSlots.get(1);
        assertEquals(SlotKind.BOOKED, bobFromAlice.getKind());
        assertEquals("Booked", bobFromAlice.getLabel());
        assertNull(bobFromAlice.getReservationId());
        assertNull(bobFromAlice.getUserId());

        TimeSlot maintSlot = aliceSlots.get(2);
        assertEquals(SlotKind.MAINTENANCE, maintSlot.getKind());
        assertEquals("Maintenance: Firmware update", maintSlot.getLabel());

        // Bob sees Alice's PENDING as redacted Requested, and his own APPROVED as MINE
        List<TimeSlot> bobSlots = availability.slots(bob, room, tomorrow, 1);
        assertEquals(3, bobSlots.size());

        TimeSlot aliceFromBob = bobSlots.get(0);
        assertEquals(SlotKind.PENDING, aliceFromBob.getKind());
        assertEquals("Requested", aliceFromBob.getLabel());
        assertNull(aliceFromBob.getReservationId());
        assertNull(aliceFromBob.getUserId());

        TimeSlot bobOwn = bobSlots.get(1);
        assertEquals(SlotKind.MINE, bobOwn.getKind());
        assertEquals("My reservation (Approved)", bobOwn.getLabel());
        assertEquals(approvedRes.getId(), bobOwn.getReservationId());

        // Manager sees full IDs and unredacted labels
        List<TimeSlot> managerSlots = availability.slots(labAdmin, room, tomorrow, 1);
        assertEquals(3, managerSlots.size());

        assertEquals(SlotKind.PENDING, managerSlots.get(0).getKind());
        assertEquals(pendingRes.getId(), managerSlots.get(0).getReservationId());
        assertNotNull(managerSlots.get(0).getUserId());
        assertTrue(managerSlots.get(0).getLabel().contains(alice.getFullName()));

        assertEquals(SlotKind.BOOKED, managerSlots.get(1).getKind());
        assertEquals(approvedRes.getId(), managerSlots.get(1).getReservationId());
        assertNotNull(managerSlots.get(1).getUserId());
        assertTrue(managerSlots.get(1).getLabel().contains(bob.getFullName()));
    }

    private ReservationRequest request(LocalDate date, String start, String end) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(room);
        req.setDate(date);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        req.setPurposeType(PurposeType.COURSEWORK);
        req.setPurpose("Lab session");
        return req;
    }
}