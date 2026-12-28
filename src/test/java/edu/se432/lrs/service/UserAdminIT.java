package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcOrgDao;
import edu.se432.lrs.dao.jdbc.JdbcUserDao;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.service.impl.AuthServiceImpl;
import edu.se432.lrs.service.impl.OrgServiceImpl;
import edu.se432.lrs.service.impl.UserServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserAdminIT {

    private final UserService users = new UserServiceImpl(TestDb.tx(), new JdbcUserDao(), new JdbcOrgDao());
    private final AuthService auth = new AuthServiceImpl(TestDb.tx(), new JdbcUserDao(), new JdbcOrgDao());
    private final OrgService orgs = new OrgServiceImpl(TestDb.tx(), new JdbcOrgDao());

    private SessionUser admin;
    private long otherAdmin;
    private long student;

    @BeforeEach
    void reset() {
        TestDb.reset();
        admin = TestDb.session(TestDb.user(Role.SYS_ADMIN, 1));
        otherAdmin = TestDb.user(Role.SYS_ADMIN, 1);
        student = TestDb.user(Role.STUDENT, 1);
    }

    @Test
    void blockAndUnblockTakeEffectAtOnce() {
        assertTrue(auth.isActive(student));
        users.block(admin, student);
        assertFalse(auth.isActive(student));
        users.unblock(admin, student);
        assertTrue(auth.isActive(student));
    }

    @Test
    void nobodyTouchesThemselvesOrAnotherSystemAdministrator() {
        for (long target : new long[]{admin.getId(), otherAdmin}) {
            assertSelfAction(() -> users.block(admin, target));
            assertSelfAction(() -> users.delete(admin, target));
            assertSelfAction(() -> users.changeRole(admin, target, Role.STUDENT, null));
            assertTrue(auth.isActive(target));
        }
    }

    @Test
    void onlyASystemAdministratorManagesUsers() {
        SessionUser labAdmin = TestDb.session(TestDb.labAdmin(1));
        assertThrows(ForbiddenException.class, () -> users.block(labAdmin, student));
        assertThrows(ForbiddenException.class, () -> users.unblock(labAdmin, student));
        assertThrows(ForbiddenException.class, () -> users.delete(labAdmin, student));
        assertThrows(ForbiddenException.class, () -> users.changeRole(labAdmin, student, Role.FACULTY, null));
    }

    @Test
    void promotionToLabAdminNeedsADepartmentAndDemotionClearsIt() {
        assertField("managedDepartmentId", () -> users.changeRole(admin, student, Role.LAB_ADMIN, null));
        assertField("managedDepartmentId", () -> users.changeRole(admin, student, Role.LAB_ADMIN, 999));

        users.changeRole(admin, student, Role.LAB_ADMIN, 2);
        User promoted = users.getById(student);
        assertEquals(Role.LAB_ADMIN, promoted.getRole());
        assertEquals(2, promoted.getManagedDepartmentId());

        users.changeRole(admin, student, Role.FACULTY, 2);
        User demoted = users.getById(student);
        assertEquals(Role.FACULTY, demoted.getRole());
        assertNull(demoted.getManagedDepartmentId());
    }

    @Test
    void nobodyIsPromotedToSystemAdministrator() {
        assertField("role", () -> users.changeRole(admin, student, Role.SYS_ADMIN, null));
        assertField("role", () -> users.changeRole(admin, student, null, null));
    }

    @Test
    void deleteRemovesTheUserAndTheirReservations() {
        long resource = TestDb.resource(ResourceType.MEETING_ROOM, 1);
        TestDb.tx().inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO reservation (resource_id, user_id, start_at, end_at, purpose_type, purpose)"
                            + " VALUES (?, ?, ?, ?, 'COURSEWORK', 'Project')")) {
                LocalDateTime start = LocalDateTime.now().plusDays(1);
                ps.setLong(1, resource);
                ps.setLong(2, student);
                ps.setObject(3, start);
                ps.setObject(4, start.plusHours(1));
                return ps.executeUpdate();
            }
        });
        assertEquals(1, reservations());

        users.delete(admin, student);

        assertThrows(NotFoundException.class, () -> users.getById(student));
        assertEquals(0, reservations());
        assertFalse(auth.isActive(student));
    }

    @Test
    void searchCombinesTextRoleAndStatus() {
        String id = users.getById(student).getUniversityId();
        assertEquals(1, users.search(id.toLowerCase(), null, null, 1).getTotal());
        assertEquals(1, users.search("STUDENT", Role.STUDENT, UserStatus.ACTIVE, 1).getTotal());
        assertEquals(0, users.search("student", Role.STUDENT, UserStatus.BLOCKED, 1).getTotal());
        assertEquals(0, users.search("%", null, null, 1).getTotal(), "% is searched as a plain character");
        assertEquals(0, users.search("' OR '1'='1", null, null, 1).getTotal());
    }

    @Test
    void passwordChangeChecksTheCurrentOne() {
        String email = users.getById(student).getEmail();
        assertField("currentPassword", () -> users.changePassword(student, "Wrong1234", "NewPass123", "NewPass123"));
        assertField("confirmPassword", () -> users.changePassword(student, TestDb.PASSWORD, "NewPass123", "NewPass124"));
        users.changePassword(student, TestDb.PASSWORD, "NewPass123", "NewPass123");
        assertEquals(student, auth.login(email, "NewPass123").getId());
    }

    @Test
    void usedFacultyAndDepartmentStay() {
        assertInUse(() -> orgs.deleteFaculty(1));
        assertInUse(() -> orgs.deleteDepartment(1));
        assertInUse(() -> orgs.updateDepartment(1, 2, "Computer Engineering"));

        orgs.updateDepartment(4, 1, "Chemical Engineering");              // no users, no resources
        assertEquals("Engineering", orgs.getDepartment(4).getFacultyName());
        orgs.deleteDepartment(4);
        assertThrows(NotFoundException.class, () -> orgs.getDepartment(4));
        assertField("name", () -> orgs.createFaculty("Science"));
    }

    private static long reservations() {
        return TestDb.tx().readOnly(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM reservation");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }

    private static void assertSelfAction(Executable e) {
        assertEquals("SELF_ACTION", assertThrows(ConflictException.class, e).getCode());
    }

    private static void assertInUse(Executable e) {
        assertEquals("IN_USE", assertThrows(ConflictException.class, e).getCode());
    }

    private static void assertField(String field, Executable e) {
        assertEquals(Set.of(field), assertThrows(ValidationException.class, e).getFieldErrors().keySet());
    }
}
