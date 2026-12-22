package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcOrgDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.service.impl.ResourceServiceImpl;
import edu.se432.lrs.storage.ImageStorage;
import edu.se432.lrs.support.TestDb;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/** Small helpers shared by the S2 integration tests. */
final class ResourceFixtures {

    private ResourceFixtures() {
    }

    static ResourceService service(Path uploadDir) {
        return new ResourceServiceImpl(TestDb.tx(), new JdbcResourceDao(), new JdbcTrainingDao(), new JdbcOrgDao(),
                new JdbcReservationDao(), new ImageStorage(uploadDir));
    }

    /** A valid form for each type, in department {@code departmentId}. */
    static Map<String, String> form(ResourceType type, int departmentId, String uniqueSuffix) {
        Map<String, String> p = new HashMap<>();
        p.put("type", type.name());
        p.put("name", type.getLabel() + " " + uniqueSuffix);
        p.put("description", "Created by a test");
        p.put("departmentId", String.valueOf(departmentId));
        p.put("location", "Building A, Room " + uniqueSuffix);
        p.put("capacity", "20");
        p.put("openTime", "08:00");
        p.put("closeTime", "18:00");
        switch (type) {   // test data only; main code never switches on the type
            case LABORATORY -> {
                p.put("labNumber", "L-" + uniqueSuffix);
                p.put("supervisor", "Dr. Supervisor");
                p.put("availableWorkstations", "12");
                p.put("supportedActivities", "Teaching");
            }
            case COMPUTER_WORKSTATION -> {
                p.put("specifications", "8 cores");
                p.put("installedSoftware", "MATLAB");
                p.put("operatingSystem", "Linux");
            }
            case SCIENTIFIC_EQUIPMENT -> {
                p.put("model", "Model X");
                p.put("serialNumber", "SN-" + uniqueSuffix);
                p.put("usageInstructions", "Read the manual");
            }
            case MEETING_ROOM -> {
                p.put("roomNumber", "M-" + uniqueSuffix);
                p.put("seatingCapacity", "15");
                p.put("facilities", "Projector");
            }
        }
        return p;
    }

    /** Inserts a reservation row directly (status given), starting {@code daysAhead} days from now at 10:00. */
    static void reservation(long resourceId, long userId, String status, int daysAhead) {
        LocalDateTime start = LocalDateTime.now().plusDays(daysAhead).withHour(10).withMinute(0).withSecond(0).withNano(0);
        exec("INSERT INTO reservation (resource_id, user_id, start_at, end_at, purpose_type, purpose, status,"
                + " rejection_reason) VALUES (?, ?, ?, ?, 'RESEARCH', 'Test', ?, ?)",
                resourceId, userId, start, start.plusHours(2), status, "REJECTED".equals(status) ? "No" : null);
    }

    static long count(String sql, Object... params) {
        try (Connection c = TestDb.dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    static void exec(String sql, Object... params) {
        try (Connection c = TestDb.dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
