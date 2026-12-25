package edu.se432.lrs.security;

import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.model.MeetingRoom;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.ScientificEquipment;
import edu.se432.lrs.model.SessionUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every row of the table in A.8, both outcomes. The resource is in faculty 1, department 10. */
class AccessPolicyTest {

    private final SessionUser student = user(Role.STUDENT, 1, null);
    private final SessionUser otherStudent = user(Role.STUDENT, 2, null);
    private final SessionUser faculty = user(Role.FACULTY, 2, null);
    private final SessionUser labAdmin = user(Role.LAB_ADMIN, 1, 10);
    private final SessionUser otherLabAdmin = user(Role.LAB_ADMIN, 1, 11);
    private final SessionUser sysAdmin = user(Role.SYS_ADMIN, 2, null);

    // ------------------------------------------------------------------ canView

    @Test
    void studentSeesOwnFacultyOrOpenToAll() {
        Resource r = room(ResourceStatus.AVAILABLE);
        assertTrue(AccessPolicy.canView(student, r, false));
        assertFalse(AccessPolicy.canView(otherStudent, r, false));
        r.setOpenToAll(true);
        assertTrue(AccessPolicy.canView(otherStudent, r, false));
    }

    @Test
    void studentNeedsTheTrainingToSeeEquipmentThatRequiresIt() {
        Resource r = equipment();
        assertFalse(AccessPolicy.canView(student, r, false));
        assertTrue(AccessPolicy.canView(student, r, true));
        assertFalse(AccessPolicy.canView(otherStudent, r, true));
    }

    @Test
    void inactiveIsVisibleOnlyToItsManagers() {
        Resource r = room(ResourceStatus.INACTIVE);
        r.setOpenToAll(true);
        assertFalse(AccessPolicy.canView(student, r, true));
        assertFalse(AccessPolicy.canView(faculty, r, true));
        assertFalse(AccessPolicy.canView(otherLabAdmin, r, true));
        assertTrue(AccessPolicy.canView(labAdmin, r, false));
        assertTrue(AccessPolicy.canView(sysAdmin, r, false));
    }

    @Test
    void facultyAndAdminsSeeEverythingThatIsNotInactive() {
        for (Resource r : new Resource[]{room(ResourceStatus.UNAVAILABLE), equipment()}) {
            assertTrue(AccessPolicy.canView(faculty, r, false));
            assertTrue(AccessPolicy.canView(otherLabAdmin, r, false));
            assertTrue(AccessPolicy.canView(sysAdmin, r, false));
        }
    }

    // --------------------------------------------------------------- canReserve

    @Test
    void studentReservesOnlyWhatIsVisible() {
        Resource r = room(ResourceStatus.AVAILABLE);
        assertTrue(AccessPolicy.canReserve(student, r, false));
        assertFalse(AccessPolicy.canReserve(otherStudent, r, false));
    }

    @ParameterizedTest
    @EnumSource(value = ResourceStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void nobodyReservesWhatIsNotAvailable(ResourceStatus status) {
        assertFalse(AccessPolicy.canReserve(student, room(status), true));
        assertFalse(AccessPolicy.canReserve(faculty, room(status), true));
    }

    @Test
    void trainingIsRequiredToReserve() {
        Resource r = equipment();
        assertFalse(AccessPolicy.canReserve(student, r, false));
        assertTrue(AccessPolicy.canReserve(student, r, true));
        assertFalse(AccessPolicy.canReserve(faculty, r, false));
        assertTrue(AccessPolicy.canReserve(faculty, r, true));
        assertTrue(AccessPolicy.canReserve(faculty, room(ResourceStatus.AVAILABLE), false));
    }

    @Test
    void adminsNeverReserve() {
        assertFalse(AccessPolicy.canReserve(labAdmin, room(ResourceStatus.AVAILABLE), true));
        assertFalse(AccessPolicy.canReserve(sysAdmin, room(ResourceStatus.AVAILABLE), true));
    }

    // ------------------------------------------------------------------ manage

    @Test
    void onlyTheDepartmentsLabAdminAndSysAdminManage() {
        Resource r = room(ResourceStatus.AVAILABLE);
        assertFalse(AccessPolicy.canManageResource(student, r));
        assertFalse(AccessPolicy.canManageResource(faculty, r));
        assertTrue(AccessPolicy.canManageResource(labAdmin, r));
        assertFalse(AccessPolicy.canManageResource(otherLabAdmin, r));
        assertTrue(AccessPolicy.canManageResource(sysAdmin, r));

        assertTrue(AccessPolicy.canManageDepartment(labAdmin, 10));
        assertFalse(AccessPolicy.canManageDepartment(labAdmin, 11));
        assertFalse(AccessPolicy.canManageDepartment(user(Role.LAB_ADMIN, 1, null), 10));
    }

    @Test
    void managedScope() {
        assertNull(AccessPolicy.managedScope(sysAdmin));
        assertEquals(10, AccessPolicy.managedScope(labAdmin));
        // null would mean "everything", so everyone else must be refused
        assertThrows(ForbiddenException.class, () -> AccessPolicy.managedScope(student));
        assertThrows(ForbiddenException.class, () -> AccessPolicy.managedScope(faculty));
        assertThrows(ForbiddenException.class, () -> AccessPolicy.managedScope(user(Role.LAB_ADMIN, 1, null)));
    }

    @Test
    void ownsReservation() {
        Reservation res = new Reservation();
        res.setUserId(student.getId());
        assertTrue(AccessPolicy.ownsReservation(student, res));
        res.setUserId(student.getId() + 1);
        assertFalse(AccessPolicy.ownsReservation(student, res));
    }

    // ---------------------------------------------------------------- fixtures

    private static SessionUser user(Role role, int facultyId, Integer managedDepartmentId) {
        return new SessionUser(7, "Test", "test@university.edu", role, facultyId, 10, managedDepartmentId);
    }

    private static Resource room(ResourceStatus status) {
        return place(new MeetingRoom(), status);
    }

    private static Resource equipment() {
        ScientificEquipment e = new ScientificEquipment();
        e.setRequiresTraining(true);
        return place(e, ResourceStatus.AVAILABLE);
    }

    private static Resource place(Resource r, ResourceStatus status) {
        r.setFacultyId(1);
        r.setDepartmentId(10);
        r.setStatus(status);
        return r;
    }
}
