package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.db.SqlWork;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.Faculty;
import edu.se432.lrs.service.OrgService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class OrgServiceImpl implements OrgService {

    private static final String FACULTY_EXISTS = "A faculty with this name already exists.";
    private static final String DEPARTMENT_EXISTS = "This faculty already has a department with that name.";

    private final Tx tx;
    private final OrgDao orgs;

    public OrgServiceImpl(Tx tx, OrgDao orgs) {
        this.tx = tx;
        this.orgs = orgs;
    }

    @Override
    public List<Faculty> listFaculties() {
        return tx.readOnly(orgs::listFaculties);
    }

    @Override
    public List<Department> listDepartments(Integer facultyId) {
        return tx.readOnly(c -> orgs.listDepartments(c, facultyId));
    }

    @Override
    public Department getDepartment(int id) {
        return tx.readOnly(c -> findDepartment(c, id));
    }

    @Override
    public Faculty createFaculty(String name) {
        String n = validName(name);
        return uniqueName(FACULTY_EXISTS, c -> findFaculty(c, orgs.insertFaculty(c, n)));
    }

    @Override
    public void renameFaculty(int id, String name) {
        String n = validName(name);
        uniqueName(FACULTY_EXISTS, c -> {
            findFaculty(c, id);
            orgs.renameFaculty(c, id, n);
            return null;
        });
    }

    @Override
    public void deleteFaculty(int id) {
        notInUse("This faculty is still in use and cannot be deleted.", c -> {
            if (!orgs.deleteFaculty(c, id)) {
                throw new NotFoundException("Faculty");
            }
            return null;
        });
    }

    @Override
    public Department createDepartment(int facultyId, String name) {
        String n = validName(name);
        return uniqueName(DEPARTMENT_EXISTS, c -> {
            requireFaculty(c, facultyId);
            return findDepartment(c, orgs.insertDepartment(c, facultyId, n));
        });
    }

    @Override
    public void updateDepartment(int id, int facultyId, String name) {
        String n = validName(name);
        uniqueName(DEPARTMENT_EXISTS, c -> {
            Department d = findDepartment(c, id);
            requireFaculty(c, facultyId);
            // Users and resources store their faculty too; moving the department would make it wrong.
            if (d.getFacultyId() != facultyId && orgs.hasMembers(c, id)) {
                throw new ConflictException("IN_USE",
                        "This department is still in use and cannot be moved to another faculty.");
            }
            orgs.updateDepartment(c, id, facultyId, n);
            return null;
        });
    }

    @Override
    public void deleteDepartment(int id) {
        notInUse("This department is still in use and cannot be deleted.", c -> {
            if (!orgs.deleteDepartment(c, id)) {
                throw new NotFoundException("Department");
            }
            return null;
        });
    }

    // ------------------------------------------------------------------ helpers

    private Faculty findFaculty(Connection c, int id) throws SQLException {
        return orgs.findFaculty(c, id).orElseThrow(() -> new NotFoundException("Faculty"));
    }

    private Department findDepartment(Connection c, int id) throws SQLException {
        return orgs.findDepartment(c, id).orElseThrow(() -> new NotFoundException("Department"));
    }

    private void requireFaculty(Connection c, int facultyId) throws SQLException {
        if (orgs.findFaculty(c, facultyId).isEmpty()) {
            throw new ValidationException("facultyId", "Choose a faculty.");
        }
    }

    private static String validName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.length() < 2 || n.length() > 120) {
            throw new ValidationException("name", "Must be between 2 and 120 characters.");
        }
        return n;
    }

    /** Runs the work; a violated UNIQUE constraint becomes an error of the field "name". */
    private <T> T uniqueName(String message, SqlWork<T> work) {
        try {
            return tx.inTransaction(work);
        } catch (ConflictException e) {
            throw "DUPLICATE".equals(e.getCode()) ? new ValidationException("name", message) : e;
        }
    }

    /** Runs the delete; a violated foreign key becomes ConflictException(IN_USE) with a clear message. */
    private void notInUse(String message, SqlWork<Void> work) {
        try {
            tx.inTransaction(work);
        } catch (ConflictException e) {
            throw "IN_USE".equals(e.getCode()) ? new ConflictException("IN_USE", message) : e;
        }
    }
}
