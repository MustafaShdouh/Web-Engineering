package edu.se432.lrs.service;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.ProfileForm;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;

public interface UserService {

    /** NotFoundException. */
    User getById(long id);

    Page<User> search(String q, Role role, UserStatus status, int page);

    /** ValidationException. */
    User updateProfile(long userId, ProfileForm f);

    /** ValidationException. */
    void changePassword(long userId, String current, String newPassword, String confirm);

    /** ConflictException(SELF_ACTION) on oneself or a SYS_ADMIN. */
    void block(SessionUser actor, long userId);

    void unblock(SessionUser actor, long userId);

    /** Also deletes the user's reservations. ConflictException(SELF_ACTION) on oneself or a SYS_ADMIN. */
    void delete(SessionUser actor, long userId);

    /**
     * role is STUDENT, FACULTY or LAB_ADMIN; LAB_ADMIN requires a department, the others clear it.
     * ValidationException, ConflictException(SELF_ACTION).
     */
    void changeRole(SessionUser actor, long userId, Role role, Integer managedDepartmentId);
}
