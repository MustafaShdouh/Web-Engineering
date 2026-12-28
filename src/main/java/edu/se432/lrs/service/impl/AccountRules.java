package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.model.Department;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

/** Field rules of A.11 shared by registration, profile and password change. Each adds its message to errors. */
final class AccountRules {

    private AccountRules() {
    }

    static void checkFullName(String fullName, Map<String, String> errors) {
        if (fullName == null || fullName.length() < 2 || fullName.length() > 120) {
            errors.put("fullName", "Must be between 2 and 120 characters.");
        }
    }

    /** field is the form name of the new password: "password" or "newPassword". */
    static void checkNewPassword(String field, String password, String confirm, Map<String, String> errors) {
        if (password == null || password.length() < 8 || password.length() > 72
                || password.chars().noneMatch(Character::isLetter)
                || password.chars().noneMatch(Character::isDigit)) {
            errors.put(field, "Must be 8 to 72 characters with at least one letter and one digit.");
        } else if (!password.equals(confirm)) {
            errors.put("confirmPassword", "The passwords do not match.");
        }
    }

    /** The faculty exists, and the department exists and belongs to it. */
    static void checkFacultyAndDepartment(Connection c, OrgDao orgs, Integer facultyId, Integer departmentId,
                                          Map<String, String> errors) throws SQLException {
        if (facultyId == null || orgs.findFaculty(c, facultyId).isEmpty()) {
            errors.put("facultyId", "Choose a faculty.");
            return;
        }
        Optional<Department> d = departmentId == null ? Optional.empty() : orgs.findDepartment(c, departmentId);
        if (d.isEmpty() || d.get().getFacultyId() != facultyId) {
            errors.put("departmentId", "Choose a department of the selected faculty.");
        }
    }

    static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
