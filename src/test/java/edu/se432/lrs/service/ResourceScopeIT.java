package edu.se432.lrs.service;

import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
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

/** A LAB_ADMIN works only inside the department they manage; a SYS_ADMIN works everywhere. */
class ResourceScopeIT {

    private static final int MY_DEPT = 1;
    private static final int OTHER_DEPT = 5;

    @TempDir
    Path uploads;

    private ResourceService service;
    private SessionUser labAdmin;
    private SessionUser sysAdmin;
    private Resource otherLab;

    @BeforeEach
    void setUp() {
        TestDb.reset();
        service = ResourceFixtures.service(uploads);
        labAdmin = TestDb.session(TestDb.labAdmin(MY_DEPT));
        sysAdmin = TestDb.session(TestDb.user(Role.SYS_ADMIN, MY_DEPT));
        otherLab = service.create(sysAdmin, ResourceFixtures.form(ResourceType.LABORATORY, OTHER_DEPT, "9"), null);
    }

    @Test
    void labAdminCreatesInManagedDepartmentAndFacultyComesFromIt() {
        Resource r = service.create(labAdmin, ResourceFixtures.form(ResourceType.MEETING_ROOM, MY_DEPT, "1"), null);
        assertEquals(MY_DEPT, r.getDepartmentId());
        assertEquals(1, r.getFacultyId());
        assertEquals(labAdmin.getId(), r.getCreatedBy());
    }

    @Test
    void labAdminCannotCreateInAnotherDepartment() {
        Map<String, String> form = ResourceFixtures.form(ResourceType.MEETING_ROOM, OTHER_DEPT, "1");
        assertThrows(ForbiddenException.class, () -> service.create(labAdmin, form, null));
    }

    @Test
    void labAdminGetsNotFoundOnAnotherDepartmentsResource() {
        long id = otherLab.getId();
        Map<String, String> form = ResourceFixtures.form(ResourceType.LABORATORY, OTHER_DEPT, "9");
        assertThrows(NotFoundException.class, () -> service.update(labAdmin, id, form, null));
        assertThrows(NotFoundException.class, () -> service.delete(labAdmin, id));
        assertThrows(NotFoundException.class, () -> service.changeStatus(labAdmin, id, ResourceStatus.INACTIVE));
    }

    @Test
    void labAdminCannotMoveOwnResourceToAnotherDepartment() {
        Resource mine = service.create(labAdmin, ResourceFixtures.form(ResourceType.LABORATORY, MY_DEPT, "1"), null);
        Map<String, String> form = ResourceFixtures.form(ResourceType.LABORATORY, OTHER_DEPT, "1");
        assertThrows(ForbiddenException.class, () -> service.update(labAdmin, mine.getId(), form, null));
    }

    @Test
    void labAdminListSeesOnlyOwnDepartment() {
        service.create(labAdmin, ResourceFixtures.form(ResourceType.LABORATORY, MY_DEPT, "1"), null);
        assertEquals(1, service.listManaged(labAdmin, null, null, null, 1).getTotal());
        assertEquals(2, service.listManaged(sysAdmin, null, null, null, 1).getTotal());
    }

    @Test
    void sysAdminCanEditAnyResource() {
        Map<String, String> form = ResourceFixtures.form(ResourceType.LABORATORY, OTHER_DEPT, "9");
        form.put("name", "Edited by the system admin");

        service.update(sysAdmin, otherLab.getId(), form, null);
        service.changeStatus(sysAdmin, otherLab.getId(), ResourceStatus.UNAVAILABLE);

        Resource r = service.getById(otherLab.getId());
        assertEquals("Edited by the system admin", r.getName());
        assertEquals(ResourceStatus.UNAVAILABLE, r.getStatus());
    }

    @Test
    void studentsCannotManageResources() {
        SessionUser student = TestDb.session(TestDb.user(Role.STUDENT, MY_DEPT));
        Map<String, String> form = ResourceFixtures.form(ResourceType.LABORATORY, MY_DEPT, "1");
        assertThrows(ForbiddenException.class, () -> service.create(student, form, null));
        assertThrows(ForbiddenException.class, () -> service.listManaged(student, null, null, null, 1));
    }

    @Test
    void studentOfAnotherFacultyDoesNotSeeAClosedResource() {
        SessionUser student = TestDb.session(TestDb.user(Role.STUDENT, MY_DEPT));   // faculty 1, lab is faculty 3
        assertThrows(NotFoundException.class, () -> service.getForUser(student, otherLab.getId()));
    }
}
