package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.dao.UserDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.AuthenticationException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.RegistrationForm;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.security.Passwords;
import edu.se432.lrs.service.AuthService;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class AuthServiceImpl implements AuthService {

    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+");
    private static final Pattern UNIVERSITY_ID = Pattern.compile("[A-Za-z0-9-]{4,20}");

    /** Verified when the email is unknown, so that both failures take the same time. */
    private static final String DUMMY_HASH = Passwords.hash("no-such-user");

    private final Tx tx;
    private final UserDao users;
    private final OrgDao orgs;
    private final String emailDomain;

    public AuthServiceImpl(Tx tx, UserDao users, OrgDao orgs) {
        this.tx = tx;
        this.users = users;
        this.orgs = orgs;
        String domain = System.getenv("LRS_EMAIL_DOMAIN");
        this.emailDomain = domain == null || domain.isBlank() ? "university.edu" : domain.trim();
    }

    @Override
    public User register(RegistrationForm f) {
        String fullName = AccountRules.trim(f.getFullName());
        String email = f.getEmail() == null ? "" : f.getEmail().trim().toLowerCase(Locale.ROOT);
        String universityId = f.getUniversityId() == null ? "" : f.getUniversityId().trim();

        Map<String, String> errors = new LinkedHashMap<>();
        AccountRules.checkFullName(fullName, errors);
        if (email.length() > 160 || !EMAIL.matcher(email).matches()) {
            errors.put("email", "Enter a valid email address.");
        } else if (!email.substring(email.indexOf('@') + 1).equalsIgnoreCase(emailDomain)) {
            errors.put("email", "Use your university email (@" + emailDomain + ").");
        }
        AccountRules.checkNewPassword("password", f.getPassword(), f.getConfirmPassword(), errors);
        if (!UNIVERSITY_ID.matcher(universityId).matches()) {
            errors.put("universityId", "Must be 4 to 20 letters, digits or hyphens.");
        }
        if (f.getAccountType() != Role.STUDENT && f.getAccountType() != Role.FACULTY) {
            errors.put("accountType", "Choose Student or Faculty member.");
        }

        // Hashing is slow on purpose, so it is done before the transaction takes a connection.
        String hash = errors.isEmpty() ? Passwords.hash(f.getPassword()) : null;

        try {
            return tx.inTransaction(c -> {
                AccountRules.checkFacultyAndDepartment(c, orgs, f.getFacultyId(), f.getDepartmentId(), errors);
                if (!errors.isEmpty()) {
                    throw new ValidationException(errors);
                }
                if (users.existsEmail(c, email)) {
                    throw emailTaken();
                }
                if (users.existsUniversityId(c, universityId)) {
                    throw universityIdTaken();
                }
                User u = new User();
                u.setFullName(fullName);
                u.setEmail(email);
                u.setUniversityId(universityId);
                u.setFacultyId(f.getFacultyId());
                u.setDepartmentId(f.getDepartmentId());
                u.setRole(f.getAccountType());
                u.setStatus(UserStatus.ACTIVE);
                long id = users.insert(c, u, hash);
                return users.findById(c, id).orElseThrow(() -> new NotFoundException("User"));
            });
        } catch (ConflictException e) {
            // Two people registered the same value at the same moment: the unique index decided.
            if ("DUPLICATE".equals(e.getCode())) {
                throw e.getMessage().contains("ux_user_email") ? emailTaken() : universityIdTaken();
            }
            throw e;
        }
    }

    @Override
    public SessionUser login(String email, String password) {
        record Account(User user, String hash) {
        }
        Account account = email == null ? null : tx.readOnly(c -> {
            User u = users.findByEmail(c, email.trim()).orElse(null);
            return u == null ? null : new Account(u, users.findPasswordHash(c, u.getId()).orElse(null));
        });

        boolean correct = Passwords.verify(password, account == null ? DUMMY_HASH : account.hash());
        if (account == null || !correct) {
            throw new AuthenticationException("BAD_CREDENTIALS", "Invalid email or password.");
        }
        // Only someone who knows the password learns that the account is blocked.
        if (account.user().getStatus() == UserStatus.BLOCKED) {
            throw new AuthenticationException("ACCOUNT_BLOCKED",
                    "This account has been blocked. Contact the system administrator.");
        }
        return SessionUser.from(account.user());
    }

    @Override
    public boolean isActive(long userId) {
        return tx.readOnly(c -> users.findById(c, userId)
                .map(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElse(false));
    }

    private static ConflictException emailTaken() {
        return new ConflictException("EMAIL_TAKEN", "An account with this email already exists.");
    }

    private static ConflictException universityIdTaken() {
        return new ConflictException("UNIVERSITY_ID_TAKEN", "An account with this university ID already exists.");
    }
}
