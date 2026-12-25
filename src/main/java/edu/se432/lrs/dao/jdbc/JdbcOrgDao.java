package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.Faculty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcOrgDao implements OrgDao {

    private static final String SELECT_DEPARTMENT = """
            SELECT d.id, d.faculty_id, f.name AS faculty_name, d.name
            FROM department d JOIN faculty f ON f.id = d.faculty_id
            """;

    @Override
    public List<Faculty> listFaculties(Connection c) throws SQLException {
        List<Faculty> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id, name FROM faculty ORDER BY name, id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(mapFaculty(rs));
            }
        }
        return out;
    }

    @Override
    public Optional<Faculty> findFaculty(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, name FROM faculty WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFaculty(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public int insertFaculty(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO faculty (name) VALUES (?) RETURNING id")) {
            ps.setString(1, name);
            return returnedId(ps);
        }
    }

    @Override
    public void renameFaculty(Connection c, int id, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE faculty SET name = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean deleteFaculty(Connection c, int id) throws SQLException {
        return delete(c, "DELETE FROM faculty WHERE id = ?", id);
    }

    @Override
    public List<Department> listDepartments(Connection c, Integer facultyId) throws SQLException {
        String where = facultyId == null ? "" : " WHERE d.faculty_id = ?";
        List<Department> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                SELECT_DEPARTMENT + where + " ORDER BY f.name, d.name, d.id")) {
            if (facultyId != null) {
                ps.setInt(1, facultyId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapDepartment(rs));
                }
            }
        }
        return out;
    }

    @Override
    public Optional<Department> findDepartment(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_DEPARTMENT + " WHERE d.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDepartment(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public int insertDepartment(Connection c, int facultyId, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO department (faculty_id, name) VALUES (?, ?) RETURNING id")) {
            ps.setInt(1, facultyId);
            ps.setString(2, name);
            return returnedId(ps);
        }
    }

    @Override
    public void updateDepartment(Connection c, int id, int facultyId, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE department SET faculty_id = ?, name = ? WHERE id = ?")) {
            ps.setInt(1, facultyId);
            ps.setString(2, name);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean deleteDepartment(Connection c, int id) throws SQLException {
        return delete(c, "DELETE FROM department WHERE id = ?", id);
    }

    @Override
    public boolean hasMembers(Connection c, int departmentId) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM app_user WHERE department_id = ?)"
                + " OR EXISTS (SELECT 1 FROM resource WHERE department_id = ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.setInt(2, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static int returnedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static boolean delete(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private static Faculty mapFaculty(ResultSet rs) throws SQLException {
        Faculty f = new Faculty();
        f.setId(rs.getInt("id"));
        f.setName(rs.getString("name"));
        return f;
    }

    private static Department mapDepartment(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getInt("id"));
        d.setFacultyId(rs.getInt("faculty_id"));
        d.setFacultyName(rs.getString("faculty_name"));
        d.setName(rs.getString("name"));
        return d;
    }
}
