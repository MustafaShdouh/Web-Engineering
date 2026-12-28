package edu.se432.lrs.service;

import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.TrainingAuthorization;

import java.util.List;

/** Training authorizations on scientific equipment that requires training (owner S2). */
public interface TrainingService {

    boolean isAuthorized(long userId, long resourceId);

    /**
     * Validation("email") if there is no ACTIVE STUDENT or FACULTY user with this email.
     * Returns false when the user was already authorized (nothing changes).
     */
    boolean grant(SessionUser actor, long resourceId, String userEmail);

    void revoke(SessionUser actor, long resourceId, long userId);

    List<TrainingAuthorization> list(SessionUser actor, long resourceId);
}
