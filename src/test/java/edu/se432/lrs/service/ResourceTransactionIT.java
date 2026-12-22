package edu.se432.lrs.service;

import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Course testing item "database transaction integrity" for resources: multi-table writes are all or nothing. */
class ResourceTransactionIT {

    private static final int DEPT = 1;

    @TempDir
    Path uploads;

    private ResourceService service;
    private SessionUser admin;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = ResourceFixtures.service(uploads);
        admin = TestDb.session(TestDb.user(Role.SYS_ADMIN, DEPT));
    }

    @Test
    void duplicateSerialNumberIsAConflictAndLeavesNoOrphanBaseRow() {
        service.create(admin, ResourceFixtures.form(ResourceType.SCIENTIFIC_EQUIPMENT, DEPT, "1"), null);
        long before = ResourceFixtures.count("SELECT count(*) FROM resource");

        Map<String, String> again = ResourceFixtures.form(ResourceType.SCIENTIFIC_EQUIPMENT, DEPT, "2");
        again.put("serialNumber", "SN-1");
        ConflictException e = assertThrows(ConflictException.class, () -> service.create(admin, again, null));

        assertEquals("DUPLICATE", e.getCode());
        assertEquals(before, ResourceFixtures.count("SELECT count(*) FROM resource"));
        assertEquals(0, ResourceFixtures.count("SELECT count(*) FROM resource r WHERE NOT EXISTS"
                + " (SELECT 1 FROM scientific_equipment s WHERE s.resource_id = r.id)"));
    }

    @Test
    void updateFailingInSubtypeTableLeavesBaseRowUnchanged() {
        service.create(admin, ResourceFixtures.form(ResourceType.SCIENTIFIC_EQUIPMENT, DEPT, "1"), null);
        Resource second = service.create(admin,
                ResourceFixtures.form(ResourceType.SCIENTIFIC_EQUIPMENT, DEPT, "2"), null);

        Map<String, String> change = ResourceFixtures.form(ResourceType.SCIENTIFIC_EQUIPMENT, DEPT, "2");
        change.put("name", "Renamed equipment");
        change.put("serialNumber", "SN-1");                    // taken: the subtype UPDATE fails
        assertThrows(ConflictException.class, () -> service.update(admin, second.getId(), change, null));

        assertEquals("Scientific Equipment 2", service.getById(second.getId()).getName());
    }

    @Test
    void deleteWithUpcomingApprovedReservationIsRefusedAndNothingIsDeleted() {
        Resource lab = service.create(admin, ResourceFixtures.form(ResourceType.LABORATORY, DEPT, "1"), null);
        long student = TestDb.user(Role.STUDENT, DEPT);
        ResourceFixtures.reservation(lab.getId(), student, "APPROVED", 2);

        ConflictException e = assertThrows(ConflictException.class, () -> service.delete(admin, lab.getId()));

        assertEquals("HAS_ACTIVE_RESERVATIONS", e.getCode());
        assertEquals(1, ResourceFixtures.count("SELECT count(*) FROM resource WHERE id = ?", lab.getId()));
        assertEquals(1, ResourceFixtures.count("SELECT count(*) FROM laboratory WHERE resource_id = ?", lab.getId()));
        assertEquals(1, ResourceFixtures.count("SELECT count(*) FROM reservation WHERE resource_id = ?", lab.getId()));
    }

    @Test
    void deleteWithoutUpcomingReservationsRemovesBaseAndSubtypeRows() {
        Resource lab = service.create(admin, ResourceFixtures.form(ResourceType.LABORATORY, DEPT, "1"), null);
        long student = TestDb.user(Role.STUDENT, DEPT);
        ResourceFixtures.reservation(lab.getId(), student, "CANCELLED", 2);   // not active: does not block

        service.delete(admin, lab.getId());

        assertEquals(0, ResourceFixtures.count("SELECT count(*) FROM resource WHERE id = ?", lab.getId()));
        assertEquals(0, ResourceFixtures.count("SELECT count(*) FROM laboratory WHERE resource_id = ?", lab.getId()));
    }
}
