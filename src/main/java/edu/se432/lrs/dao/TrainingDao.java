package edu.se432.lrs.dao;

import edu.se432.lrs.model.TrainingAuthorization;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

/** Training authorizations for scientific equipment that requires training (owner S2). */
public interface TrainingDao {

    boolean exists(Connection c, long userId, long resourceId) throws SQLException;

    /** Ids of every resource the user is authorized on (S3 search scope). */
    Set<Long> resourceIdsFor(Connection c, long userId) throws SQLException;

    /** Inserts the authorization; does nothing if it already exists. */
    void grant(Connection c, long userId, long resourceId, long grantedBy) throws SQLException;

    boolean revoke(Connection c, long userId, long resourceId) throws SQLException;

    /** Authorized users of a resource, ordered by name. */
    List<TrainingAuthorization> listByResource(Connection c, long resourceId) throws SQLException;
}
