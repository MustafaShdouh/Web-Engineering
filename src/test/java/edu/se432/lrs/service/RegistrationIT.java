package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcOrgDao;
import edu.se432.lrs.dao.jdbc.JdbcUserDao;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.RegistrationForm;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.security.Passwords;
import edu.se432.lrs.service.impl.AuthServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationIT {

    private final AuthService auth = new AuthServiceImpl(TestDb.tx(), new JdbcUserDao(), new JdbcOrgDao());

    @BeforeEach
    void reset() {
        TestDb.reset();
    }

    @Test
    void validRegistrationStoresTheUserWithABcryptHash() {
        User u = auth.register(form());

        assertEquals("Sara Ahmad", u.getFullName());
        assertEquals("sara@university.edu", u.getEmail());
        assertEquals(Role.STUDENT, u.getRole());
        assertEquals(UserStatus.ACTIVE, u.getStatus());
        assertEquals("Engineering", u.getFacultyName());
        String hash = TestDb.tx().readOnly(c -> new JdbcUserDao().findPasswordHash(c, u.getId())).orElseThrow();
        assertTrue(hash.startsWith("$2"));
        assertTrue(Passwords.verify("Secret123", hash));
    }

    @Test
    void duplicateEmailInAnotherCaseIsTaken() {
        auth.register(form());
        RegistrationForm f = form();
        f.setEmail("SARA@University.edu");
        f.setUniversityId("2024-0002");
        assertEquals("EMAIL_TAKEN", assertThrows(ConflictException.class, () -> auth.register(f)).getCode());
    }

    @Test
    void duplicateUniversityIdIsTaken() {
        auth.register(form());
        RegistrationForm f = form();
        f.setEmail("other@university.edu");
        assertEquals("UNIVERSITY_ID_TAKEN", assertThrows(ConflictException.class, () -> auth.register(f)).getCode());
    }

    @Test
    void departmentOfAnotherFacultyIsAFieldError() {
        RegistrationForm f = form();
        f.setDepartmentId(3);
        assertFieldErrors(f, "departmentId");
    }

    @Test
    void wrongEmailDomainIsAFieldError() {
        RegistrationForm f = form();
        f.setEmail("sara@gmail.com");
        assertFieldErrors(f, "email");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"SYS_ADMIN", "LAB_ADMIN"})
    void nobodyRegistersAsAnAdministrator(Role role) {
        RegistrationForm f = form();
        f.setAccountType(role);
        assertFieldErrors(f, "accountType");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Short1", "onlyletters", "1234567890"})
    void weakPasswordIsAFieldError(String password) {
        RegistrationForm f = form();
        f.setPassword(password);
        f.setConfirmPassword(password);
        assertFieldErrors(f, "password");
    }

    @Test
    void differentConfirmationIsAFieldError() {
        RegistrationForm f = form();
        f.setConfirmPassword("Secret124");
        assertFieldErrors(f, "confirmPassword");
    }

    @Test
    void emptyFormReportsEveryField() {
        assertFieldErrors(new RegistrationForm(),
                "fullName", "email", "password", "universityId", "facultyId", "accountType");
    }

    private void assertFieldErrors(RegistrationForm f, String... fields) {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register(f));
        assertEquals(Set.of(fields), e.getFieldErrors().keySet());
    }

    private static RegistrationForm form() {
        RegistrationForm f = new RegistrationForm();
        f.setFullName("  Sara Ahmad ");
        f.setEmail("Sara@university.edu");
        f.setPassword("Secret123");
        f.setConfirmPassword("Secret123");
        f.setUniversityId("2024-0001");
        f.setFacultyId(1);
        f.setDepartmentId(1);
        f.setAccountType(Role.STUDENT);
        return f;
    }
}
