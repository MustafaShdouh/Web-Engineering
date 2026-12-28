package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.UserDao;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.User;
import edu.se432.lrs.model.UserStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUserDao implements UserDao {

    private static final String SELECT = """
            SELECT u.id, u.full_name, u.email, u.university_id, u.faculty_id, f.name AS faculty_name,
                   u.department_id, d.name AS department_name, u.role, u.status,
                   u.managed_department_id, m.name AS managed_department_name, u.created_at
            FROM app_user u
            JOIN faculty f ON f.id = u.faculty_id
            JOIN department d ON d.id = u.department_id
            LEFT JOIN department m ON m.id = u.managed_department_id
            """;

    @Override
    public long insert(Connection c, User u, String passwordHash) throws SQLException {
        String sql = """
                INSERT INTO app_user (full_name, email, password_hash, university_id, faculty_id, department_id,
                                      role, status, managed_department_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, passwordHash);
            ps.setString(4, u.getUniversityId());
            ps.setInt(5, u.getFacultyId());
            ps.setInt(6, u.getDepartmentId());
            ps.setString(7, u.getRole().name());
            ps.setString(8, u.getStatus().name());
            ps.setObject(9, u.getManagedDepartmentId());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    @Override
    public Optional<User> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.id = ?")) {
            ps.setLong(1, id);
            return one(ps);
        }
    }

    @Override
    public Optional<User> findByEmail(Connection c, String email) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE lower(u.email) = lower(?)")) {
            ps.setString(1, email);
            return one(ps);
        }
    }

    @Override
    public Optional<String> findPasswordHash(Connection c, long userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM app_user WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }

    @Override
    public Page<User> search(Connection c, String q, Role role, UserStatus status, int page, int size)
            throws SQLException {
        // Only fixed fragments are joined here; every value goes through a ? placeholder.
        StringBuilder where = new StringBuilder(" WHERE TRUE");
        List<Object> params = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            where.append(" AND (u.full_name ILIKE ? OR u.email ILIKE ? OR u.university_id ILIKE ?)");
            String like = "%" + escapeLike(q.trim()) + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (role != null) {
            where.append(" AND u.role = ?");
            params.add(role.name());
        }
        if (status != null) {
            where.append(" AND u.status = ?");
            params.add(status.name());
        }

        long total;
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM app_user u" + where)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getLong(1);
            }
        }

        List<User> items = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                SELECT + where + " ORDER BY u.full_name, u.id LIMIT ? OFFSET ?")) {
            int next = bind(ps, params);
            ps.setInt(next, size);
            ps.setLong(next + 1, (page - 1L) * size);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(map(rs));
                }
            }
        }
        return new Page<>(items, page, size, total);
    }

    @Override
    public boolean existsEmail(Connection c, String email) throws SQLException {
        return exists(c, "SELECT 1 FROM app_user WHERE lower(email) = lower(?)", email);
    }

    @Override
    public boolean existsUniversityId(Connection c, String universityId) throws SQLException {
        return exists(c, "SELECT 1 FROM app_user WHERE university_id = ?", universityId);
    }

    @Override
    public void updateProfile(Connection c, long id, String fullName, int facultyId, int departmentId)
            throws SQLException {
        String sql = "UPDATE app_user SET full_name = ?, faculty_id = ?, department_id = ?, updated_at = now()"
                + " WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setInt(2, facultyId);
            ps.setInt(3, departmentId);
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void updatePasswordHash(Connection c, long id, String hash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE app_user SET password_hash = ?, updated_at = now() WHERE id = ?")) {
            ps.setString(1, hash);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void updateStatus(Connection c, long id, UserStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE app_user SET status = ?, updated_at = now() WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void updateRole(Connection c, long id, Role role, Integer managedDepartmentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE app_user SET role = ?, managed_department_id = ?, updated_at = now() WHERE id = ?")) {
            ps.setString(1, role.name());
            ps.setObject(2, managedDepartmentId);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM app_user WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static boolean exists(Connection c, String sql, String value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Binds the values from index 1 and returns the next free index. */
    private static int bind(PreparedStatement ps, List<Object> params) throws SQLException {
        int i = 1;
        for (Object p : params) {
            ps.setObject(i++, p);
        }
        return i;
    }

    /** So that % and _ typed by the user are searched as plain characters. */
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Optional<User> one(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(map(rs)) : Optional.empty();
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setUniversityId(rs.getString("university_id"));
        u.setFacultyId(rs.getInt("faculty_id"));
        u.setFacultyName(rs.getString("faculty_name"));
        u.setDepartmentId(rs.getInt("department_id"));
        u.setDepartmentName(rs.getString("department_name"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setStatus(UserStatus.valueOf(rs.getString("status")));
        u.setManagedDepartmentId(rs.getObject("managed_department_id", Integer.class));
        u.setManagedDepartmentName(rs.getString("managed_department_name"));
        u.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return u;
    }
}
