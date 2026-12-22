package edu.se432.lrs.dao;

import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.factory.ResourceFactoryProvider;
import edu.se432.lrs.model.ComputerWorkstation;
import edu.se432.lrs.model.Laboratory;
import edu.se432.lrs.model.MeetingRoom;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.ScientificEquipment;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Round trip of every type through the database: insert, then findById builds the same subclass (fromRow). */
class ResourceDaoIT {

    private final Tx tx = TestDb.tx();
    private final ResourceDao dao = new JdbcResourceDao();

    @BeforeEach
    void setUp() {
        TestDb.reset();
    }

    private static Map<String, String> form(ResourceType type, int dept, String n) {
        Map<String, String> p = new HashMap<>();
        p.put("name", type.getLabel() + " " + n);
        p.put("description", "Round trip");
        p.put("departmentId", String.valueOf(dept));
        p.put("location", "Hall " + n);
        p.put("capacity", "24");
        p.put("openTime", "09:00");
        p.put("closeTime", "17:30");
        p.put("openToAll", "on");
        p.put("categoryId", "1".equals(n) && type == ResourceType.LABORATORY ? "1" : "");
        p.put("labNumber", "L-" + n);
        p.put("supervisor", "Dr. Who");
        p.put("availableWorkstations", "10");
        p.put("supportedActivities", "Teaching");
        p.put("specifications", "16 GB");
        p.put("installedSoftware", "Python");
        p.put("operatingSystem", "Linux");
        p.put("model", "Model " + n);
        p.put("serialNumber", "SN-" + type + "-" + n);
        p.put("usageInstructions", "Careful");
        p.put("requiresTraining", "on");
        p.put("trainingNotes", "Notes");
        p.put("roomNumber", "R-" + n);
        p.put("seatingCapacity", "12");
        p.put("facilities", "Screen");
        return p;
    }

    private long insert(ResourceType type, int dept, String n) {
        Resource r = ResourceFactoryProvider.forType(type).fromForm(form(type, dept, n));
        r.setFacultyId(dept <= 2 ? 1 : dept <= 4 ? 2 : 3);
        return tx.inTransaction(c -> dao.insert(c, r));
    }

    @ParameterizedTest
    @EnumSource(ResourceType.class)
    void insertThenFindByIdReturnsSameSubclassAndValues(ResourceType type) {
        long id = insert(type, 1, "1");

        Resource r = tx.readOnly(c -> dao.findById(c, id)).orElseThrow();

        assertEquals(type, r.getType());
        assertEquals(id, r.getId());
        assertEquals(type.getLabel() + " 1", r.getName());
        assertEquals("Round trip", r.getDescription());
        assertEquals(1, r.getDepartmentId());
        assertEquals("Computer Engineering", r.getDepartmentName());
        assertEquals("Engineering", r.getFacultyName());
        assertEquals("Hall 1", r.getLocation());
        assertEquals(24, r.getCapacity());
        assertEquals(LocalTime.of(9, 0), r.getOpenTime());
        assertEquals(LocalTime.of(17, 30), r.getCloseTime());
        assertTrue(r.isOpenToAll());
        assertEquals(ResourceStatus.AVAILABLE, r.getStatus());

        if (r instanceof Laboratory lab) {
            assertEquals("L-1", lab.getLabNumber());
            assertEquals("Dr. Who", lab.getSupervisor());
            assertEquals(10, lab.getAvailableWorkstations());
            assertEquals("Teaching", lab.getSupportedActivities());
            assertEquals(1, lab.getCategoryId());
            assertEquals("Teaching Lab", lab.getCategoryName());
        } else if (r instanceof ComputerWorkstation cw) {
            assertEquals("16 GB", cw.getSpecifications());
            assertEquals("Python", cw.getInstalledSoftware());
            assertEquals("Linux", cw.getOperatingSystem());
        } else if (r instanceof ScientificEquipment se) {
            assertEquals("Model 1", se.getModel());
            assertEquals("SN-SCIENTIFIC_EQUIPMENT-1", se.getSerialNumber());
            assertEquals("Careful", se.getUsageInstructions());
            assertTrue(se.isRequiresTraining());
            assertEquals("Notes", se.getTrainingNotes());
        } else {
            MeetingRoom room = assertInstanceOf(MeetingRoom.class, r);
            assertEquals("R-1", room.getRoomNumber());
            assertEquals(12, room.getSeatingCapacity());
            assertEquals("Screen", room.getFacilities());
        }
    }

    @Test
    void updateChangesBaseAndSubtypeRows() {
        long id = insert(ResourceType.MEETING_ROOM, 1, "1");
        Map<String, String> p = form(ResourceType.MEETING_ROOM, 1, "2");
        MeetingRoom changed = (MeetingRoom) ResourceFactoryProvider.forType(ResourceType.MEETING_ROOM).fromForm(p);
        changed.setId(id);
        changed.setFacultyId(1);

        tx.inTransaction(c -> {
            dao.update(c, changed);
            return null;
        });

        MeetingRoom r = (MeetingRoom) tx.readOnly(c -> dao.findById(c, id)).orElseThrow();
        assertEquals("Meeting Room 2", r.getName());
        assertEquals("R-2", r.getRoomNumber());
    }

    @Test
    void findByIdsKeepsTheOrderOfIds() {
        long a = insert(ResourceType.LABORATORY, 1, "1");
        long b = insert(ResourceType.MEETING_ROOM, 1, "2");
        long c = insert(ResourceType.COMPUTER_WORKSTATION, 1, "3");

        List<Resource> found = tx.readOnly(conn -> dao.findByIds(conn, List.of(c, a, 999_999L, b)));

        assertEquals(List.of(c, a, b), found.stream().map(Resource::getId).toList());
        assertInstanceOf(ComputerWorkstation.class, found.get(0));
        assertInstanceOf(Laboratory.class, found.get(1));
        assertInstanceOf(MeetingRoom.class, found.get(2));
    }

    @Test
    void findForManagementFiltersByDepartmentTypeStatusAndText() {
        long lab1 = insert(ResourceType.LABORATORY, 1, "1");
        long room1 = insert(ResourceType.MEETING_ROOM, 1, "2");
        insert(ResourceType.LABORATORY, 5, "3");
        tx.inTransaction(c -> {
            dao.updateStatus(c, room1, ResourceStatus.INACTIVE);
            return null;
        });

        assertEquals(3, page(null, null, null, null).getTotal());
        assertEquals(List.of(lab1, room1), ids(page(1, null, null, null)));
        assertEquals(List.of(lab1), ids(page(1, ResourceType.LABORATORY, null, null)));
        assertEquals(List.of(room1), ids(page(1, null, ResourceStatus.INACTIVE, null)));
        assertEquals(List.of(room1), ids(page(null, null, null, "meeting")));
        assertEquals(List.of(lab1), ids(page(null, null, null, "HALL 1")));      // matches location, any case
        assertEquals(0, page(null, null, null, "%").getTotal());                  // % is literal, not a wildcard
    }

    @Test
    void findForManagementPaginatesTwentyPerPage() {
        for (int i = 0; i < 23; i++) {
            insert(ResourceType.COMPUTER_WORKSTATION, 1, String.format("%02d", i));
        }
        Page<Resource> second = tx.readOnly(c -> dao.findForManagement(c, null, null, null, null, 2, 20));
        assertEquals(23, second.getTotal());
        assertEquals(2, second.getTotalPages());
        assertEquals(3, second.getItems().size());
    }

    @Test
    void lockForUpdateLoadsTheResource() {
        long id = insert(ResourceType.LABORATORY, 1, "1");
        Resource r = tx.inTransaction(c -> dao.lockForUpdate(c, id)).orElseThrow();
        assertInstanceOf(Laboratory.class, r);
        assertTrue(tx.inTransaction(c -> dao.lockForUpdate(c, 424242L)).isEmpty());
    }

    private Page<Resource> page(Integer dept, ResourceType type, ResourceStatus status, String q) {
        return tx.readOnly(c -> dao.findForManagement(c, dept, type, status, q, 1, 20));
    }

    private static List<Long> ids(Page<Resource> p) {
        return p.getItems().stream().map(Resource::getId).toList();
    }
}
