package edu.se432.lrs.support;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;

/**
 * Shared helper for every integration test (*IT) in LabRes.
 *
 * <p>Connects to the test database given by {@code LRS_TEST_DB_URL}
 * (default {@code jdbc:postgresql://localhost:5432/labres_test}) with
 * {@code LRS_DB_USER} / {@code LRS_DB_PASSWORD} (default {@code labres} / {@code labres}).
 *
 * <p>Typical use:
 * <pre>
 * &#64;BeforeEach void setUp() { TestDb.reset(); }
 * long student = TestDb.user(Role.STUDENT, 1);
 * long lab     = TestDb.resource(ResourceType.LABORATORY, 1);
 * SessionUser me = TestDb.session(student);
 * </pre>
 */
public final class TestDb {

    /** Password of every user created by the fixtures. */
    public static final String PASSWORD = "Passw0rd!";

    private static final AtomicInteger SEQ = new AtomicInteger();
    private static volatile HikariDataSource dataSource;
    private static volatile String passwordHash;

    private TestDb() {
    }

    // ------------------------------------------------------------------ connection

    /** One pooled DataSource for the whole test JVM (25 connections, so 20-thread tests really run in parallel). */
    public static DataSource dataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (TestDb.class) {
                ds = dataSource;
                if (ds == null) {
                    HikariConfig cfg = new HikariConfig();
                    cfg.setJdbcUrl(env("LRS_TEST_DB_URL", "jdbc:postgresql://localhost:5432/labres_test"));
                    cfg.setUsername(env("LRS_DB_USER", "labres"));
                    cfg.setPassword(env("LRS_DB_PASSWORD", "labres"));
                    cfg.setMaximumPoolSize(25);
                    cfg.setPoolName("labres-test");
                    ds = new HikariDataSource(cfg);
                    dataSource = ds;
                    Runtime.getRuntime().addShutdownHook(new Thread(dataSource::close));
                }
            }
        }
        return ds;
    }

    public static Tx tx() {
        return new Tx(dataSource());
    }

    // ------------------------------------------------------------------ reset

    /** Drops and recreates everything: runs db/schema.sql then db/seed.sql, statement by statement, in one connection. */
    public static void reset() {
        List<String> statements = new ArrayList<>();
        statements.addAll(splitSql(read("schema.sql")));
        statements.addAll(splitSql(read("seed.sql")));
        try (Connection c = dataSource().getConnection(); Statement st = c.createStatement()) {
            for (String sql : statements) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("TestDb.reset failed: " + e.getMessage(), e);
        }
    }

    /**
     * Splits a SQL script into statements on ';', ignoring semicolons inside
     * single-quoted strings, double-quoted identifiers and -- or /* *&#47; comments
     * (seed.sql has a semicolon inside a comment).
     */
    static List<String> splitSql(String script) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int n = script.length();
        int i = 0;
        while (i < n) {
            char ch = script.charAt(i);
            char next = i + 1 < n ? script.charAt(i + 1) : '\0';
            if (ch == '-' && next == '-') {                       // line comment
                while (i < n && script.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (ch == '/' && next == '*') {                       // block comment
                int end = script.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                continue;
            }
            if (ch == '\'' || ch == '"') {                       // quoted text, '' escapes included
                int j = i + 1;
                while (j < n) {
                    if (script.charAt(j) == ch) {
                        if (j + 1 < n && script.charAt(j + 1) == ch) {
                            j += 2;
                            continue;
                        }
                        break;
                    }
                    j++;
                }
                int end = Math.min(j + 1, n);
                cur.append(script, i, end);
                i = end;
                continue;
            }
            if (ch == ';') {
                addIfNotBlank(out, cur);
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
            i++;
        }
        addIfNotBlank(out, cur);
        return out;
    }

    private static void addIfNotBlank(List<String> out, StringBuilder sb) {
        String s = sb.toString().trim();
        if (!s.isEmpty()) {
            out.add(s);
        }
    }

    private static String read(String name) {
        Path p = dbFolder().resolve(name);
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + p.toAbsolutePath(), e);
        }
    }

    /** The project's db/ folder; Maven runs tests with the project root as working directory. */
    private static Path dbFolder() {
        String base = System.getProperty("basedir", System.getProperty("user.dir"));
        return Path.of(base, "db");
    }

    // ------------------------------------------------------------------ fixtures

    /**
     * Inserts an ACTIVE user. Faculty is taken from the department. Email {@code <role>-<n>@university.edu},
     * password {@link #PASSWORD}. A LAB_ADMIN created here manages {@code departmentId}.
     */
    public static long user(Role role, int departmentId) {
        Integer managed = role == Role.LAB_ADMIN ? departmentId : null;
        return insertUser(role, departmentId, managed);
    }

    /** Inserts a LAB_ADMIN who belongs to and manages {@code managedDepartmentId}. */
    public static long labAdmin(int managedDepartmentId) {
        return insertUser(Role.LAB_ADMIN, managedDepartmentId, managedDepartmentId);
    }

    /** Inserts an AVAILABLE resource of the given type with a valid subtype row and hours 08:00..20:00. */
    public static long resource(ResourceType type, int departmentId) {
        int n = SEQ.incrementAndGet();
        Integer capacity = (type == ResourceType.LABORATORY || type == ResourceType.MEETING_ROOM) ? 20 : null;
        String base = "INSERT INTO resource (type, name, description, faculty_id, department_id, location, capacity,"
                + " status, open_time, close_time, open_to_all)"
                + " SELECT ?, ?, ?, d.faculty_id, d.id, ?, ?, 'AVAILABLE', ?, ?, FALSE FROM department d WHERE d.id = ?"
                + " RETURNING id";
        try (Connection c = dataSource().getConnection()) {
            long id;
            try (PreparedStatement ps = c.prepareStatement(base)) {
                ps.setString(1, type.name());
                ps.setString(2, "Test " + type.getLabel() + " " + n);
                ps.setString(3, "Created by TestDb");
                ps.setString(4, "Test Building, Room " + n);
                ps.setObject(5, capacity);
                ps.setObject(6, LocalTime.of(8, 0));
                ps.setObject(7, LocalTime.of(20, 0));
                ps.setInt(8, departmentId);
                id = returnedId(ps, "department " + departmentId);
            }
            try (PreparedStatement ps = c.prepareStatement(subtypeSql(type))) {
                ps.setLong(1, id);
                switch (type) {
                    case LABORATORY -> {
                        ps.setString(2, "L-" + n);
                        ps.setString(3, "Dr. Test Supervisor");
                        ps.setInt(4, 10);
                        ps.setString(5, "Teaching and research");
                    }
                    case COMPUTER_WORKSTATION -> {
                        ps.setString(2, "16 cores, 64 GB RAM");
                        ps.setString(3, "MATLAB, Python");
                        ps.setString(4, "Linux");
                    }
                    case SCIENTIFIC_EQUIPMENT -> {
                        ps.setString(2, "Model X");
                        ps.setString(3, "SN-TEST-" + n);
                        ps.setString(4, "Read the manual first");
                    }
                    case MEETING_ROOM -> {
                        ps.setString(2, "M-" + n);
                        ps.setInt(3, 20);
                        ps.setString(4, "Projector, whiteboard");
                    }
                }
                ps.executeUpdate();
            }
            return id;
        } catch (SQLException e) {
            throw new IllegalStateException("TestDb.resource failed: " + e.getMessage(), e);
        }
    }

    /** The session snapshot of a user created by the fixtures, as S1 would put it in the HttpSession at login. */
    public static SessionUser session(long userId) {
        String sql = "SELECT id, full_name, email, role, faculty_id, department_id, managed_department_id"
                + " FROM app_user WHERE id = ?";
        try (Connection c = dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("No such user " + userId);
                }
                int managed = rs.getInt("managed_department_id");
                Integer managedOrNull = rs.wasNull() ? null : managed;
                return new SessionUser(rs.getLong("id"), rs.getString("full_name"), rs.getString("email"),
                        Role.valueOf(rs.getString("role")), rs.getInt("faculty_id"), rs.getInt("department_id"),
                        managedOrNull);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("TestDb.session failed: " + e.getMessage(), e);
        }
    }

    private static String subtypeSql(ResourceType type) {
        return switch (type) {
            case LABORATORY -> "INSERT INTO laboratory (resource_id, lab_number, supervisor, available_workstations,"
                    + " supported_activities) VALUES (?, ?, ?, ?, ?)";
            case COMPUTER_WORKSTATION -> "INSERT INTO computer_workstation (resource_id, specifications,"
                    + " installed_software, operating_system) VALUES (?, ?, ?, ?)";
            case SCIENTIFIC_EQUIPMENT -> "INSERT INTO scientific_equipment (resource_id, model, serial_number,"
                    + " usage_instructions, requires_training) VALUES (?, ?, ?, ?, FALSE)";
            case MEETING_ROOM -> "INSERT INTO meeting_room (resource_id, room_number, seating_capacity, facilities)"
                    + " VALUES (?, ?, ?, ?)";
        };
    }

    private static long insertUser(Role role, int departmentId, Integer managedDepartmentId) {
        int n = SEQ.incrementAndGet();
        String sql = "INSERT INTO app_user (full_name, email, password_hash, university_id, faculty_id, department_id,"
                + " role, status, managed_department_id)"
                + " SELECT ?, ?, ?, ?, d.faculty_id, d.id, ?, 'ACTIVE', ? FROM department d WHERE d.id = ?"
                + " RETURNING id";
        try (Connection c = dataSource().getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String roleName = role.name().toLowerCase().replace('_', '-');
            ps.setString(1, "Test " + role.getLabel() + " " + n);
            ps.setString(2, roleName + "-" + n + "@university.edu");
            ps.setString(3, passwordHash());
            ps.setString(4, "T-" + n);
            ps.setString(5, role.name());
            ps.setObject(6, managedDepartmentId);
            ps.setInt(7, departmentId);
            return returnedId(ps, "department " + departmentId);
        } catch (SQLException e) {
            throw new IllegalStateException("TestDb.user failed: " + e.getMessage(), e);
        }
    }

    private static long returnedId(PreparedStatement ps, String what) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalArgumentException("No such " + what);
            }
            return rs.getLong(1);
        }
    }

    /** BCrypt cost 12 is slow (~0.3 s), so the hash of PASSWORD is computed once per JVM. */
    private static String passwordHash() {
        String h = passwordHash;
        if (h == null) {
            h = BCrypt.withDefaults().hashToString(12, PASSWORD.toCharArray());
            passwordHash = h;
        }
        return h;
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
