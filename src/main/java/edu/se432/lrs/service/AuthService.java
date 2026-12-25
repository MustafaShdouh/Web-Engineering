package edu.se432.lrs.service;

import edu.se432.lrs.model.RegistrationForm;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.User;

public interface AuthService {

    /** ValidationException, ConflictException(EMAIL_TAKEN | UNIVERSITY_ID_TAKEN). */
    User register(RegistrationForm f);

    /** AuthenticationException(BAD_CREDENTIALS | ACCOUNT_BLOCKED). */
    SessionUser login(String email, String password);

    /** False for a blocked or deleted user. Asked by AuthenticationFilter on every protected request. */
    boolean isActive(long userId);
}
