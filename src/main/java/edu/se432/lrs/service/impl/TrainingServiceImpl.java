package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.dao.UserDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.TrainingAuthorization;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.TrainingService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Training authorizations. They exist only for scientific equipment that requires training, and
 * they are what makes such equipment visible and reservable for a student (A.8).
 */
public class TrainingServiceImpl implements TrainingService {

    private final Tx tx;
    private final TrainingDao training;
    private final ResourceDao resources;
    private final UserDao users;

    public TrainingServiceImpl(Tx tx, TrainingDao training, ResourceDao resources, UserDao users) {
        this.tx = tx;
        this.training = training;
        this.resources = resources;
        this.users = users;
    }

    @Override
    public boolean isAuthorized(long userId, long resourceId) {
        return tx.readOnly(c -> training.exists(c, userId, resourceId));
    }

    @Override
    public boolean grant(SessionUser actor, long resourceId, String userEmail) {
        String email = userEmail == null ? "" : userEmail.trim();
        if (email.isEmpty()) {
            throw new ValidationException("email", "Enter the user's email.");
        }
        return tx.inTransaction(c -> {
            trainingResource(c, actor, resourceId);
            User u = users.findByEmail(c, email)
                    .orElseThrow(() -> new ValidationException("email", "No user has this email."));
            if (u.getStatus() != UserStatus.ACTIVE || (u.getRole() != Role.STUDENT && u.getRole() != Role.FACULTY)) {
                throw new ValidationException("email", "Only active students and faculty members can be authorized.");
            }
            if (training.exists(c, u.getId(), resourceId)) {
                return false;                             // granting twice changes nothing
            }
            training.grant(c, u.getId(), resourceId, actor.getId());
            return true;
        });
    }

    @Override
    public void revoke(SessionUser actor, long resourceId, long userId) {
        tx.inTransaction(c -> {
            trainingResource(c, actor, resourceId);
            training.revoke(c, userId, resourceId);
            return null;
        });
    }

    @Override
    public List<TrainingAuthorization> list(SessionUser actor, long resourceId) {
        return tx.readOnly(c -> {
            trainingResource(c, actor, resourceId);
            return training.listByResource(c, resourceId);
        });
    }

    /** The resource must exist, be managed by the actor and require training; otherwise 404. */
    private Resource trainingResource(Connection c, SessionUser actor, long resourceId) throws SQLException {
        return resources.findById(c, resourceId)
                .filter(r -> AccessPolicy.canManageResource(actor, r) && r.isRequiresTraining())
                .orElseThrow(() -> new NotFoundException("Resource"));
    }
}
