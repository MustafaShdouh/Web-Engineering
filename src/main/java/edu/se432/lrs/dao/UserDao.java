package edu.se432.lrs.dao;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/** SQL on app_user (owner S1). */
public interface UserDao {

    /** Returns the new id; role and status are taken from u. */
    long insert(Connection c, User u, String passwordHash) throws SQLException;

    Optional<User> findById(Connection c, long id) throws SQLException;

    /** Case-insensitive. */
    Optional<User> findByEmail(Connection c, String email) throws SQLException;

    Optional<String> findPasswordHash(Connection c, long userId) throws SQLException;

    /** q matches name, email or university ID; every filter may be null. */
    Page<User> search(Connection c, String q, Role role, UserStatus status, int page, int size) throws SQLException;

    boolean existsEmail(Connection c, String email) throws SQLException;

    boolean existsUniversityId(Connection c, String universityId) throws SQLException;

    void updateProfile(Connection c, long id, String fullName, int facultyId, int departmentId) throws SQLException;

    void updatePasswordHash(Connection c, long id, String hash) throws SQLException;

    void updateStatus(Connection c, long id, UserStatus status) throws SQLException;

    void updateRole(Connection c, long id, Role role, Integer managedDepartmentId) throws SQLException;

    boolean delete(Connection c, long id) throws SQLException;
}
