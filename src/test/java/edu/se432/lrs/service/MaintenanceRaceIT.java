package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.model.PurposeType;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaintenanceRaceIT {

    private static final int DEPT = 1;
    private static final int THREADS_PER_SIDE = 10;

    private final Tx tx = TestDb.tx();
    private ReservationService reservations;
    private MaintenanceService maintenance;
    private long room;
    private SessionUser labAdmin;
    private List<SessionUser> students;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        SettingsService settings = new SettingsServiceImpl(tx, new JdbcSettingsDao());
        JdbcResourceDao resourceDao = new JdbcResourceDao();
        JdbcReservationDao reservationDao = new JdbcReservationDao();
        JdbcMaintenanceDao maintenanceDao = new JdbcMaintenanceDao();

        reservations = new ReservationServiceImpl(
                tx, reservationDao, new JdbcReservationHistoryDao(),
                resourceDao, maintenanceDao, new JdbcTrainingDao(), settings
        );
        maintenance = new MaintenanceServiceImpl(tx, maintenanceDao, resourceDao, reservationDao);

        room = TestDb.resource(ResourceType.MEETING_ROOM, DEPT);
        labAdmin = TestDb.session(TestDb.labAdmin(DEPT));
        students = new ArrayList<>(THREADS_PER_SIDE);
        for (int i = 0; i < THREADS_PER_SIDE; i++) {
            students.add(TestDb.session(TestDb.user(Role.STUDENT, DEPT)));
        }
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void concurrentMaintenanceAndReservationRequestsAllowExactlyOneWinner() throws Exception {
        int totalThreads = THREADS_PER_SIDE * 2;
        LocalDateTime start = tomorrow.atTime(10, 0);
        LocalDateTime end = tomorrow.atTime(12, 0);

        CountDownLatch ready = new CountDownLatch(totalThreads);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(totalThreads);

        AtomicInteger maintenanceWins = new AtomicInteger();
        AtomicInteger reservationWins = new AtomicInteger();
        List<String> maintenanceConflictCodes = Collections.synchronizedList(new ArrayList<>());
        List<String> reservationConflictCodes = Collections.synchronizedList(new ArrayList<>());
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());

        ExecutorService pool = Executors.newFixedThreadPool(totalThreads);
        try {
            for (int i = 0; i < THREADS_PER_SIDE; i++) {
                final int idx = i;
                pool.submit(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        maintenance.schedule(labAdmin, room, start, end, "Race check " + idx);
                        maintenanceWins.incrementAndGet();
                    } catch (ConflictException e) {
                        maintenanceConflictCodes.add(e.getCode());
                    } catch (Throwable t) {
                        unexpected.add(t);
                    } finally {
                        done.countDown();
                    }
                });

                pool.submit(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        ReservationRequest req = new ReservationRequest();
                        req.setResourceId(room);
                        req.setDate(tomorrow);
                        req.setStartTime(LocalTime.of(10, 0));
                        req.setEndTime(LocalTime.of(12, 0));
                        req.setPurposeType(PurposeType.COURSEWORK);
                        req.setPurpose("Race booking " + idx);
                        reservations.create(students.get(idx), req);
                        reservationWins.incrementAndGet();
                    } catch (ConflictException e) {
                        reservationConflictCodes.add(e.getCode());
                    } catch (Throwable t) {
                        unexpected.add(t);
                    } finally {
                        done.countDown();
                    }
                });
            }

            assertTrue(ready.await(15, TimeUnit.SECONDS), "Workers did not reach start barrier");
            go.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS), "Workers did not finish in time");
        } finally {
            pool.shutdownNow();
        }

        assertTrue(unexpected.isEmpty(), () -> "Unexpected errors: " + unexpected);
        assertEquals(1, maintenanceWins.get() + reservationWins.get());
        assertEquals(totalThreads - 1, maintenanceConflictCodes.size() + reservationConflictCodes.size());

        if (maintenanceWins.get() == 1) {
            assertTrue(maintenanceConflictCodes.stream().allMatch("OVERLAP"::equals));
            assertTrue(reservationConflictCodes.stream().allMatch("MAINTENANCE"::equals));
        } else {
            assertTrue(maintenanceConflictCodes.stream().allMatch("RESERVATIONS_EXIST"::equals));
            assertTrue(reservationConflictCodes.stream().allMatch("OVERLAP"::equals));
        }

        assertEquals(maintenanceWins.get(), countActiveRows("maintenance_window", "SCHEDULED"));
        assertEquals(reservationWins.get(), countActiveRows("reservation", "PENDING', 'APPROVED"));
    }

    private int countActiveRows(String table, String statusesSql) throws Exception {
        String sql = "SELECT COUNT(*) FROM " + table
                + " WHERE resource_id = ? AND status IN ('" + statusesSql + "')";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, room);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }
}