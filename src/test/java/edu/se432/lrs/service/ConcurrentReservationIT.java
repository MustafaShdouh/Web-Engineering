package edu.se432.lrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Course testing item: correct handling of simultaneous reservation requests.
 * 20 threads, 20 different users, released at the same instant by a CountDownLatch.
 */
class ConcurrentReservationIT {

    private static final int THREADS = 20;
    private static final int DEPT = 1;

    private final Tx tx = TestDb.tx();
    private ReservationService service;
    private long lab;
    private final List<SessionUser> users = new ArrayList<>();
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = new ReservationServiceImpl(tx, new JdbcReservationDao(), new JdbcReservationHistoryDao(),
                new JdbcResourceDao(), new JdbcMaintenanceDao(), new JdbcTrainingDao(),
                new SettingsServiceImpl(tx, new JdbcSettingsDao()));
        lab = TestDb.resource(ResourceType.LABORATORY, DEPT);
        users.clear();
        for (int i = 0; i < THREADS; i++) {
            users.add(TestDb.session(TestDb.user(Role.STUDENT, DEPT)));
        }
        tomorrow = LocalDate.now().plusDays(1);
    }

    @Test
    void sameSlotHasExactlyOneWinner() throws Exception {
        List<String> outcomes = race(i -> request(LocalTime.of(10, 0), LocalTime.of(11, 0)));

        long successes = outcomes.stream().filter("OK"::equals).count();
        long overlaps = outcomes.stream().filter("OVERLAP"::equals).count();
        System.out.printf("Same slot, %d threads: %d success, %d OVERLAP, outcomes=%s%n",
                THREADS, successes, overlaps, outcomes);

        assertEquals(1, successes, "exactly one request wins");
        assertEquals(THREADS - 1, overlaps, "every other request gets OVERLAP");
        assertEquals(1, countRows("PENDING"), "exactly one PENDING row in the table");
        assertEquals(1, countRows(null), "no other row was written");
    }

    @Test
    void disjointSlotsAllSucceed() throws Exception {
        // 20 consecutive 15-minute slots: 08:00-08:15, 08:15-08:30, ... 12:45-13:00.
        List<String> outcomes = race(i -> {
            LocalTime start = LocalTime.of(8, 0).plusMinutes(15L * i);
            return request(start, start.plusMinutes(15));
        });
        System.out.printf("Disjoint slots, %d threads: outcomes=%s%n", THREADS, outcomes);

        assertTrue(outcomes.stream().allMatch("OK"::equals), outcomes.toString());
        assertEquals(THREADS, countRows("PENDING"));
    }

    /** Runs user i with request(i) on its own thread; all threads start together. Returns "OK" or the conflict code. */
    private List<String> race(IntFunction<ReservationRequest> requestFor) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                SessionUser user = users.get(i);
                ReservationRequest req = requestFor.apply(i);
                Callable<String> task = () -> {
                    ready.countDown();
                    go.await();
                    try {
                        service.create(user, req);
                        return "OK";
                    } catch (ConflictException e) {
                        return e.getCode();
                    }
                };
                futures.add(pool.submit(task));
            }
            assertTrue(ready.await(30, TimeUnit.SECONDS), "all threads ready");
            go.countDown();
            List<String> outcomes = new ArrayList<>();
            for (Future<String> f : futures) {
                outcomes.add(f.get(60, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private ReservationRequest request(LocalTime start, LocalTime end) {
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(lab);
        req.setDate(tomorrow);
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPurposeType(PurposeType.COURSEWORK);
        req.setPurpose("Concurrency test");
        return req;
    }

    private long countRows(String status) throws SQLException {
        String sql = "SELECT count(*) FROM reservation WHERE resource_id = ?"
                + (status == null ? "" : " AND status = ?");
        try (Connection c = TestDb.dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, lab);
            if (status != null) {
                ps.setString(2, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
