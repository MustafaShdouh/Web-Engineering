package edu.se432.lrs.dao;

import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.Faculty;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** SQL on faculty and department (owner S1). */
public interface OrgDao {

    /** Ordered by name. */
    List<Faculty> listFaculties(Connection c) throws SQLException;

    Optional<Faculty> findFaculty(Connection c, int id) throws SQLException;

    int insertFaculty(Connection c, String name) throws SQLException;

    void renameFaculty(Connection c, int id, String name) throws SQLException;

    boolean deleteFaculty(Connection c, int id) throws SQLException;

    /** Departments of one faculty, or all when facultyId is null; ordered by faculty name, then name. */
    List<Department> listDepartments(Connection c, Integer facultyId) throws SQLException;

    Optional<Department> findDepartment(Connection c, int id) throws SQLException;

    int insertDepartment(Connection c, int facultyId, String name) throws SQLException;

    void updateDepartment(Connection c, int id, int facultyId, String name) throws SQLException;

    boolean deleteDepartment(Connection c, int id) throws SQLException;

    /** True if a user or a resource belongs to the department (both also store its faculty). */
    boolean hasMembers(Connection c, int departmentId) throws SQLException;
}
