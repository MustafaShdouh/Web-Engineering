package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcOrgDao;
import edu.se432.lrs.dao.jdbc.JdbcUserDao;
import edu.se432.lrs.exception.AuthenticationException;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.service.impl.AuthServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginIT {

    private final AuthService auth = new AuthServiceImpl(TestDb.tx(), new JdbcUserDao(), new JdbcOrgDao());

    private SessionUser labAdmin;

    @BeforeEach
    void reset() {
        TestDb.reset();
        labAdmin = TestDb.session(TestDb.labAdmin(3));
    }

    @Test
    void correctCredentialsGiveTheSessionUser() {
        SessionUser u = auth.login(labAdmin.getEmail().toUpperCase(), TestDb.PASSWORD);
        assertEquals(labAdmin.getId(), u.getId());
        assertEquals(Role.LAB_ADMIN, u.getRole());
        assertEquals(3, u.getManagedDepartmentId());
    }

    @Test
    void seededSystemAdministratorCanLogIn() {
        assertEquals(Role.SYS_ADMIN, auth.login("admin@university.edu", "ChangeMe!2026").getRole());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() {
        AuthenticationException wrong = fail(labAdmin.getEmail(), "Wrong1234");
        AuthenticationException unknown = fail("nobody@university.edu", TestDb.PASSWORD);
        assertEquals("BAD_CREDENTIALS", wrong.getCode());
        assertEquals("BAD_CREDENTIALS", unknown.getCode());
        assertEquals(wrong.getMessage(), unknown.getMessage());
        assertEquals("BAD_CREDENTIALS", fail(null, null).getCode());
    }

    @Test
    void blockedUserIsToldOnlyWithTheRightPassword() {
        TestDb.tx().inTransaction(c -> {
            new JdbcUserDao().updateStatus(c, labAdmin.getId(), UserStatus.BLOCKED);
            return null;
        });
        assertEquals("ACCOUNT_BLOCKED", fail(labAdmin.getEmail(), TestDb.PASSWORD).getCode());
        assertEquals("BAD_CREDENTIALS", fail(labAdmin.getEmail(), "Wrong1234").getCode());
    }

    private AuthenticationException fail(String email, String password) {
        return assertThrows(AuthenticationException.class, () -> auth.login(email, password));
    }
}
