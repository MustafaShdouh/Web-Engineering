package edu.se432.lrs.dao;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Resources (owner S2). Reads use the v_resource view; rows become objects through the factories. */
public interface ResourceDao {

    /** Inserts the base row and the subtype row on the same connection. Returns the new id. */
    long insert(Connection c, Resource r) throws SQLException;

    /** Updates the base row and the subtype row. Does not touch status or image. */
    void update(Connection c, Resource r) throws SQLException;

    /** Deletes the resource; subtype rows, reservations, maintenance and training rows cascade. */
    boolean delete(Connection c, long id) throws SQLException;

    Optional<Resource> findById(Connection c, long id) throws SQLException;

    /** Loads the resources with these ids, in the same order as {@code ids}. Missing ids are skipped. */
    List<Resource> findByIds(Connection c, List<Long> ids) throws SQLException;

    /** {@code SELECT ... FROM resource WHERE id = ? FOR UPDATE}, then loads it. */
    Optional<Resource> lockForUpdate(Connection c, long id) throws SQLException;

    /** Every filter is optional (null = no filter). {@code q} matches name or location. */
    Page<Resource> findForManagement(Connection c, Integer departmentId, ResourceType type,
                                     ResourceStatus status, String q, int page, int size) throws SQLException;

    void updateStatus(Connection c, long id, ResourceStatus status) throws SQLException;

    void updateImagePath(Connection c, long id, String imagePath) throws SQLException;

    /** True when the category exists and belongs to {@code type} (S2 addition used by ResourceService). */
    boolean categoryMatchesType(Connection c, int categoryId, ResourceType type) throws SQLException;
}
