package edu.se432.lrs.dao;

import edu.se432.lrs.model.ResourceCategory;
import edu.se432.lrs.model.ResourceType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Resource categories (owner S2). */
public interface CategoryDao {

    /** Ordered by type, then name. {@code type} null = all. */
    List<ResourceCategory> list(Connection c, ResourceType type) throws SQLException;

    Optional<ResourceCategory> findById(Connection c, int id) throws SQLException;

    int insert(Connection c, ResourceType type, String name) throws SQLException;

    void rename(Connection c, int id, String name) throws SQLException;

    boolean delete(Connection c, int id) throws SQLException;
}
