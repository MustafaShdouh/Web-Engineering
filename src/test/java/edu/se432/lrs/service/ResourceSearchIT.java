package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceSearchDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.service.impl.MaintenanceServiceImpl;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.ResourceSearchServiceImpl;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceSearchIT {

    private final Tx tx = TestDb.tx();
    private ResourceSearchService search;
    private ReservationService reservations;
    private MaintenanceService maintenance;

    private int facA;
    private int deptA;
    private int facB;
    private int deptB;

    private SessionUser studentA;
    private SessionUser facultyA;
    private SessionUser labAdminA;
    private SessionUser sysAdmin;
    private LocalDate tomorrow;

    private long roboticsLab;
    private long chemLab;
    private long gpuWs;
    private long linuxWs;
    private long microscopeTrained;
    private long spectrometerTrained;
    private long openRoom;
    private long facBPrivateLab;
    private long busyResRoom;
    private long maintWindowRoom;
    private long underMaintLab;
    private long inactiveDeptALab;
    private long inactiveDeptBLab;

    @BeforeEach
    void setUp() throws SQLException {
        TestDb.reset();
        loadTwoFaculties();

        JdbcResourceDao resourceDao = new JdbcResourceDao();
        JdbcReservationDao reservationDao = new JdbcReservationDao();
        JdbcMaintenanceDao maintenanceDao = new JdbcMaintenanceDao();
        JdbcTrainingDao trainingDao = new JdbcTrainingDao();
        SettingsService settings = new SettingsServiceImpl(tx, new JdbcSettingsDao());

        search = new ResourceSearchServiceImpl(tx, new JdbcResourceSearchDao(), resourceDao, trainingDao);
        reservations = new ReservationServiceImpl(
                tx, reservationDao, new JdbcReservationHistoryDao(),
                resourceDao, maintenanceDao, trainingDao, settings
        );
        maintenance = new MaintenanceServiceImpl(tx, maintenanceDao, resourceDao, reservationDao);

        studentA = TestDb.session(TestDb.user(Role.STUDENT, deptA));
        facultyA = TestDb.session(TestDb.user(Role.FACULTY, deptA));
        labAdminA = TestDb.session(TestDb.labAdmin(deptA));
        sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, deptA));
        tomorrow = LocalDate.now().plusDays(1);

        roboticsLab = TestDb.resource(ResourceType.LABORATORY, deptA);
        updateResource(roboticsLab, "Robotics Lab 100%", "Eng-101", 30, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));

        chemLab = TestDb.resource(ResourceType.LABORATORY, deptA);
        updateResource(chemLab, "Chemistry Lab_2", "Eng-102", 15, ResourceStatus.AVAILABLE,
                false, LocalTime.of(9, 0), LocalTime.of(17, 0));

        gpuWs = TestDb.resource(ResourceType.COMPUTER_WORKSTATION, deptA);
        updateResource(gpuWs, "GPU Workstation Alpha", "Eng-201", null, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        updateSoftware(gpuWs, "CUDA, PyTorch, TensorFlow");

        linuxWs = TestDb.resource(ResourceType.COMPUTER_WORKSTATION, deptA);
        updateResource(linuxWs, "Linux Workstation Beta", "Eng-202", null, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        updateSoftware(linuxWs, "MATLAB, Docker");

        microscopeTrained = TestDb.resource(ResourceType.SCIENTIFIC_EQUIPMENT, deptA);
        updateResource(microscopeTrained, "Electron Microscope", "Eng-301", null, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        setRequiresTraining(microscopeTrained, true);

        spectrometerTrained = TestDb.resource(ResourceType.SCIENTIFIC_EQUIPMENT, deptA);
        updateResource(spectrometerTrained, "UV Spectrometer", "Eng-302", null, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        setRequiresTraining(spectrometerTrained, true);

        openRoom = TestDb.resource(ResourceType.MEETING_ROOM, deptB);
        updateResource(openRoom, "Open Seminar Room", "Sci-101", 40, ResourceStatus.AVAILABLE,
                true, null, null);

        // Name decoy ("Lab 1000") verifies '%' in "100%" is escaped
        facBPrivateLab = TestDb.resource(ResourceType.LABORATORY, deptB);
        updateResource(facBPrivateLab, "Biology Lab 1000", "Sci-102", 20, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));

        busyResRoom = TestDb.resource(ResourceType.MEETING_ROOM, deptA);
        updateResource(busyResRoom, "Booked Meeting Room", "Eng-103", 12, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        ReservationRequest req = new ReservationRequest();
        req.setResourceId(busyResRoom);
        req.setDate(tomorrow);
        req.setStartTime(LocalTime.of(10, 0));
        req.setEndTime(LocalTime.of(12, 0));
        req.setPurposeType(PurposeType.COURSEWORK);
        req.setPurpose("Team sync");
        reservations.create(studentA, req);

        maintWindowRoom = TestDb.resource(ResourceType.MEETING_ROOM, deptA);
        updateResource(maintWindowRoom, "Window Maintenance Room", "Eng-104", 12, ResourceStatus.AVAILABLE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        maintenance.schedule(labAdminA, maintWindowRoom,
                tomorrow.atTime(10, 0), tomorrow.atTime(12, 0), "HVAC inspection");

        underMaintLab = TestDb.resource(ResourceType.LABORATORY, deptA);
        updateResource(underMaintLab, "Under Maintenance Lab", "Eng-105", 25, ResourceStatus.UNDER_MAINTENANCE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));

        // Name decoy ("LabX2") verifies '_' in "Lab_2" is escaped
        inactiveDeptALab = TestDb.resource(ResourceType.LABORATORY, deptA);
        updateResource(inactiveDeptALab, "Inactive LabX2", "Eng-106", 20, ResourceStatus.INACTIVE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));

        inactiveDeptBLab = TestDb.resource(ResourceType.LABORATORY, deptB);
        updateResource(inactiveDeptBLab, "Inactive DeptB Lab", "Sci-106", 20, ResourceStatus.INACTIVE,
                false, LocalTime.of(8, 0), LocalTime.of(20, 0));
    }

    @Test
    void accessScopeMatchesVisibilityRulesForEveryRole() throws SQLException {
        // STUDENT without training: deptA non-inactive (untrained) + openRoom
        assertEquals(
                Set.of(roboticsLab, chemLab, gpuWs, linuxWs, openRoom, busyResRoom, maintWindowRoom, underMaintLab),
                idsOf(search.search(studentA, new ResourceSearchQuery()))
        );

        // Grant training on microscopeTrained only
        grantTraining(studentA.getId(), microscopeTrained);
        assertEquals(
                Set.of(roboticsLab, chemLab, gpuWs, linuxWs, microscopeTrained, openRoom,
                        busyResRoom, maintWindowRoom, underMaintLab),
                idsOf(search.search(studentA, new ResourceSearchQuery()))
        );

        // FACULTY sees all non-inactive resources across faculties
        Set<Long> allActive = Set.of(roboticsLab, chemLab, gpuWs, linuxWs, microscopeTrained,
                spectrometerTrained, openRoom, facBPrivateLab, busyResRoom, maintWindowRoom, underMaintLab);
        assertEquals(allActive, idsOf(search.search(facultyA, new ResourceSearchQuery())));

        // LAB_ADMIN sees all non-inactive + INACTIVE only in managed department (deptA)
        Set<Long> labAdminExpected = new HashSet<>(allActive);
        labAdminExpected.add(inactiveDeptALab);
        assertEquals(labAdminExpected, idsOf(search.search(labAdminA, new ResourceSearchQuery())));

        // SYS_ADMIN sees everything including inactiveDeptBLab
        Set<Long> all = new HashSet<>(labAdminExpected);
        all.add(inactiveDeptBLab);
        assertEquals(all, idsOf(search.search(sysAdmin, new ResourceSearchQuery())));
    }

    @Test
    void eachCriterionWorksIndividuallyAndEscapesLikeWildcards() {
        // Name with LIKE escaping ('%' and '_')
        ResourceSearchQuery qPercent = new ResourceSearchQuery();
        qPercent.setName("lab 100%");
        assertEquals(Set.of(roboticsLab), idsOf(search.search(sysAdmin, qPercent)));

        ResourceSearchQuery qUnderscore = new ResourceSearchQuery();
        qUnderscore.setName("lab_2");
        assertEquals(Set.of(chemLab), idsOf(search.search(sysAdmin, qUnderscore)));

        // Type
        ResourceSearchQuery qType = new ResourceSearchQuery();
        qType.setType(ResourceType.COMPUTER_WORKSTATION);
        assertEquals(Set.of(gpuWs, linuxWs), idsOf(search.search(sysAdmin, qType)));

        // Faculty
        ResourceSearchQuery qFaculty = new ResourceSearchQuery();
        qFaculty.setFacultyId(facB);
        assertEquals(Set.of(openRoom, facBPrivateLab, inactiveDeptBLab), idsOf(search.search(sysAdmin, qFaculty)));

        // Department overrides faculty when both provided
        ResourceSearchQuery qDeptWins = new ResourceSearchQuery();
        qDeptWins.setFacultyId(facA);
        qDeptWins.setDepartmentId(deptB);
        assertEquals(Set.of(openRoom, facBPrivateLab, inactiveDeptBLab), idsOf(search.search(sysAdmin, qDeptWins)));

        // Location
        ResourceSearchQuery qLoc = new ResourceSearchQuery();
        qLoc.setLocation("eng-2");
        assertEquals(Set.of(gpuWs, linuxWs), idsOf(search.search(sysAdmin, qLoc)));

        // Status
        ResourceSearchQuery qStatus = new ResourceSearchQuery();
        qStatus.setStatus(ResourceStatus.UNDER_MAINTENANCE);
        assertEquals(Set.of(underMaintLab), idsOf(search.search(sysAdmin, qStatus)));

        // Min capacity
        ResourceSearchQuery qCap = new ResourceSearchQuery();
        qCap.setMinCapacity(25);
        assertEquals(Set.of(roboticsLab, openRoom, underMaintLab), idsOf(search.search(sysAdmin, qCap)));

        // Specifications / installed_software
        ResourceSearchQuery qSpecs = new ResourceSearchQuery();
        qSpecs.setSpecs("pytorch");
        assertEquals(Set.of(gpuWs), idsOf(search.search(sysAdmin, qSpecs)));
    }

    @Test
    void dateTimeCriterionHandlesOverlapsAdjacentHoursAndSystemDefaults() {
        // 10:00-12:00 excludes busyResRoom, maintWindowRoom, non-AVAILABLE rows; includes NULL-hours openRoom
        ResourceSearchQuery qBusy = new ResourceSearchQuery();
        qBusy.setDate(tomorrow);
        qBusy.setStartTime(LocalTime.of(10, 0));
        qBusy.setEndTime(LocalTime.of(12, 0));
        assertEquals(
                Set.of(roboticsLab, chemLab, gpuWs, linuxWs, microscopeTrained,
                        spectrometerTrained, openRoom, facBPrivateLab),
                idsOf(search.search(sysAdmin, qBusy))
        );

        // Adjacent slot (12:00-13:00) includes busyResRoom and maintWindowRoom
        ResourceSearchQuery qAdjacent = new ResourceSearchQuery();
        qAdjacent.setDate(tomorrow);
        qAdjacent.setStartTime(LocalTime.of(12, 0));
        qAdjacent.setEndTime(LocalTime.of(13, 0));
        Set<Long> adjacentIds = idsOf(search.search(sysAdmin, qAdjacent));
        assertTrue(adjacentIds.contains(busyResRoom));
        assertTrue(adjacentIds.contains(maintWindowRoom));

        // 08:00-09:00 excludes chemLab (custom open_time = 09:00)
        ResourceSearchQuery qEarly = new ResourceSearchQuery();
        qEarly.setDate(tomorrow);
        qEarly.setStartTime(LocalTime.of(8, 0));
        qEarly.setEndTime(LocalTime.of(9, 0));
        Set<Long> earlyIds = idsOf(search.search(sysAdmin, qEarly));
        assertTrue(earlyIds.contains(roboticsLab));
        assertTrue(earlyIds.contains(openRoom));
        assertTrue(!earlyIds.contains(chemLab));
    }

    @Test
    void combinesMultipleCriteriaAndPaginatesAccurately() throws SQLException {
        ResourceSearchQuery combined = new ResourceSearchQuery();
        combined.setType(ResourceType.LABORATORY);
        combined.setFacultyId(facA);
        combined.setStatus(ResourceStatus.AVAILABLE);
        combined.setMinCapacity(20);
        assertEquals(Set.of(roboticsLab), idsOf(search.search(sysAdmin, combined)));

        // Pagination: 22 matching rooms -> page 1 has 20, page 2 has 2, zero overlap
        for (int i = 1; i <= 22; i++) {
            long id = TestDb.resource(ResourceType.MEETING_ROOM, deptA);
            updateResource(id, String.format("PageRoom %02d", i), "P-" + i, 10,
                    ResourceStatus.AVAILABLE, false, LocalTime.of(8, 0), LocalTime.of(20, 0));
        }

        ResourceSearchQuery qPage1 = new ResourceSearchQuery();
        qPage1.setName("PageRoom");
        qPage1.setPage(1);
        Page<Resource> page1 = search.search(studentA, qPage1);

        ResourceSearchQuery qPage2 = new ResourceSearchQuery();
        qPage2.setName("PageRoom");
        qPage2.setPage(2);
        Page<Resource> page2 = search.search(studentA, qPage2);

        assertEquals(22L, page1.getTotal());
        assertEquals(2, page1.getTotalPages());
        assertEquals(20, page1.getItems().size());
        assertEquals(2, page2.getItems().size());

        Set<Long> ids1 = idsOf(page1);
        Set<Long> ids2 = idsOf(page2);
        ids1.retainAll(ids2);
        assertTrue(ids1.isEmpty(), "Pages must not repeat items");
    }

    // ------------------------------------------------------------------ helpers

    private Set<Long> idsOf(Page<Resource> page) {
        return page.getItems().stream().map(Resource::getId).collect(Collectors.toCollection(HashSet::new));
    }

    private void loadTwoFaculties() throws SQLException {
        String sql = "SELECT id, faculty_id FROM department ORDER BY faculty_id, id";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean gotFirst = false;
            while (rs.next()) {
                int id = rs.getInt("id");
                int fac = rs.getInt("faculty_id");
                if (!gotFirst) {
                    deptA = id;
                    facA = fac;
                    gotFirst = true;
                } else if (fac != facA) {
                    deptB = id;
                    facB = fac;
                    return;
                }
            }
        }
        throw new IllegalStateException("seed.sql must contain departments in at least two faculties");
    }

    private void updateResource(
            long id, String name, String location, Integer capacity, ResourceStatus status,
            boolean openToAll, LocalTime open, LocalTime close
    ) throws SQLException {
        String sql = "UPDATE resource SET name = ?, location = ?, capacity = ?, status = ?,"
                + " open_to_all = ?, open_time = ?, close_time = ? WHERE id = ?";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, location);
            ps.setObject(3, capacity);
            ps.setString(4, status.name());
            ps.setBoolean(5, openToAll);
            ps.setObject(6, open);
            ps.setObject(7, close);
            ps.setLong(8, id);
            ps.executeUpdate();
        }
    }

    private void updateSoftware(long resourceId, String software) throws SQLException {
        String sql = "UPDATE computer_workstation SET installed_software = ? WHERE resource_id = ?";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, software);
            ps.setLong(2, resourceId);
            ps.executeUpdate();
        }
    }

    private void setRequiresTraining(long resourceId, boolean required) throws SQLException {
        String sql = "UPDATE scientific_equipment SET requires_training = ? WHERE resource_id = ?";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, required);
            ps.setLong(2, resourceId);
            ps.executeUpdate();
        }
    }

    private void grantTraining(long userId, long resourceId) throws SQLException {
        String sql = "INSERT INTO training_authorization (user_id, resource_id) VALUES (?, ?)";
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, resourceId);
            ps.executeUpdate();
        }
    }
}