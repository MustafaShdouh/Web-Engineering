package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.dao.UserDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.ProfileForm;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.security.Passwords;
import edu.se432.lrs.service.UserService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class UserServiceImpl implements UserService {

    private static final int PAGE_SIZE = 20;

    private final Tx tx;
    private final UserDao users;
    private final OrgDao orgs;

    public UserServiceImpl(Tx tx, UserDao users, OrgDao orgs) {
        this.tx = tx;
        this.users = users;
        this.orgs = orgs;
    }

    @Override
    public User getById(long id) {
        return tx.readOnly(c -> find(c, id));
    }

    @Override
    public Page<User> search(String q, Role role, UserStatus status, int page) {
        return tx.readOnly(c -> users.search(c, q, role, status, page, PAGE_SIZE));
    }

    @Override
    public User updateProfile(long userId, ProfileForm f) {
        String fullName = AccountRules.trim(f.getFullName());
        return tx.inTransaction(c -> {
            Map<String, String> errors = new LinkedHashMap<>();
            AccountRules.checkFullName(fullName, errors);
            AccountRules.checkFacultyAndDepartment(c, orgs, f.getFacultyId(), f.getDepartmentId(), errors);
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            users.updateProfile(c, userId, fullName, f.getFacultyId(), f.getDepartmentId());
            return find(c, userId);
        });
    }

    @Override
    public void changePassword(long userId, String current, String newPassword, String confirm) {
        tx.inTransaction(c -> {
            Map<String, String> errors = new LinkedHashMap<>();
            String hash = users.findPasswordHash(c, userId).orElseThrow(() -> new NotFoundException("User"));
            if (!Passwords.verify(current, hash)) {
                errors.put("currentPassword", "The current password is not correct.");
            }
            AccountRules.checkNewPassword("newPassword", newPassword, confirm, errors);
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            users.updatePasswordHash(c, userId, Passwords.hash(newPassword));
            return null;
        });
    }

    @Override
    public void block(SessionUser actor, long userId) {
        tx.inTransaction(c -> {
            findChangeable(c, actor, userId);
            users.updateStatus(c, userId, UserStatus.BLOCKED);
            return null;
        });
    }

    @Override
    public void unblock(SessionUser actor, long userId) {
        requireSysAdmin(actor);
        tx.inTransaction(c -> {
            find(c, userId);
            users.updateStatus(c, userId, UserStatus.ACTIVE);
            return null;
        });
    }

    @Override
    public void delete(SessionUser actor, long userId) {
        tx.inTransaction(c -> {
            findChangeable(c, actor, userId);
            users.delete(c, userId);              // reservations go with it (ON DELETE CASCADE)
            return null;
        });
    }

    @Override
    public void changeRole(SessionUser actor, long userId, Role role, Integer managedDepartmentId) {
        tx.inTransaction(c -> {
            findChangeable(c, actor, userId);
            if (role == null || role == Role.SYS_ADMIN) {
                throw new ValidationException("role", "Choose Student, Faculty member or Laboratory administrator.");
            }
            Integer managed = null;               // any role but LAB_ADMIN clears the department
            if (role == Role.LAB_ADMIN) {
                if (managedDepartmentId == null || orgs.findDepartment(c, managedDepartmentId).isEmpty()) {
                    throw new ValidationException("managedDepartmentId", "Choose the department to manage.");
                }
                managed = managedDepartmentId;
            }
            users.updateRole(c, userId, role, managed);
            return null;
        });
    }

    // ------------------------------------------------------------------ helpers

    private User find(Connection c, long id) throws SQLException {
        return users.findById(c, id).orElseThrow(() -> new NotFoundException("User"));
    }

    /** Nobody can block, delete or change the role of themselves or of a SYS_ADMIN (A.8 Accounts). */
    private void findChangeable(Connection c, SessionUser actor, long userId) throws SQLException {
        requireSysAdmin(actor);
        User target = find(c, userId);
        if (target.getId() == actor.getId()) {
            throw new ConflictException("SELF_ACTION", "You cannot do this to your own account.");
        }
        if (target.getRole() == Role.SYS_ADMIN) {
            throw new ConflictException("SELF_ACTION", "You cannot do this to a system administrator.");
        }
    }

    private static void requireSysAdmin(SessionUser actor) {
        if (!actor.hasRole(Role.SYS_ADMIN)) {
            throw new ForbiddenException("Only a system administrator can manage users.");
        }
    }
}
