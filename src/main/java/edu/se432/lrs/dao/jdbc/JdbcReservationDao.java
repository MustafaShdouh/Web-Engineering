package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SlotKind;
import edu.se432.lrs.model.TimeSlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link ReservationDao}. Never opens, commits or closes the connection. */
public class JdbcReservationDao implements ReservationDao {

    private static final String SELECT =
            "SELECT r.id, r.resource_id, res.name AS resource_name, res.type AS resource_type,"
            + " res.location AS resource_location, res.department_id AS resource_department_id,"
            + " r.user_id, u.full_name AS user_full_name, u.email AS user_email,"
            + " r.start_at, r.end_at, r.purpose_type, r.purpose, r.status, r.rejection_reason, r.version,"
            + " r.created_at, r.updated_at"
            + " FROM reservation r"
            + " JOIN resource res ON res.id = r.resource_id"
            + " JOIN app_user u ON u.id = r.user_id";

    private static final String FROM_FOR_COUNT =
            "SELECT count(*) FROM reservation r"
            + " JOIN resource res ON res.id = r.resource_id"
            + " JOIN app_user u ON u.id = r.user_id";

    /** Reservations that hold their slot (the rows covered by the EXCLUDE constraint). */
    private static final String ACTIVE = "r.status IN ('PENDING','APPROVED')";

    public JdbcReservationDao() {
    }

    @Override
    public long insert(Connection c, Reservation r) throws SQLException {
        String sql = "INSERT INTO reservation (resource_id, user_id, start_at, end_at, purpose_type, purpose)"
                + " VALUES (?, ?, ?, ?, ?, ?) RETURNING id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, r.getResourceId());
            ps.setLong(2, r.getUserId());
            ps.setObject(3, r.getStartAt());
            ps.setObject(4, r.getEndAt());
            ps.setString(5, r.getPurposeType().name());
            ps.setString(6, r.getPurpose());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    @Override
    public Optional<Reservation> findById(Connection c, long id) throws SQLException {
        return findOne(c, SELECT + " WHERE r.id = ?", id);
    }

    @Override
    public Optional<Reservation> lockById(Connection c, long id) throws SQLException {
        // "OF r": lock only the reservation row, not the joined resource and user rows.
        return findOne(c, SELECT + " WHERE r.id = ? FOR UPDATE OF r", id);
    }

    @Override
    public boolean updateStatus(Connection c, long id, int expectedVersion,
                                ReservationStatus newStatus, String rejectionReason) throws SQLException {
        String sql = "UPDATE reservation SET status = ?, rejection_reason = ?, version = version + 1,"
                + " updated_at = LOCALTIMESTAMP WHERE id = ? AND version = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            ps.setString(2, rejectionReason);
            ps.setLong(3, id);
            ps.setInt(4, expectedVersion);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public Page<Reservation> findByUser(Connection c, long userId, ReservationFilter f, int size)
            throws SQLException {
        Where w = new Where();
        w.and("r.user_id = ?", userId);
        applyFilter(w, f);
        String order = f != null && f.isUpcomingOnly()
                ? " ORDER BY r.start_at ASC, r.id ASC"
                : " ORDER BY r.start_at DESC, r.id DESC";
        return page(c, w, order, pageOf(f), size);
    }

    @Override
    public Page<Reservation> findForManagement(Connection c, Integer departmentId, ReservationFilter f, int size)
            throws SQLException {
        Where w = new Where();
        if (departmentId != null) {
            w.and("res.department_id = ?", departmentId);
        }
        applyFilter(w, f);
        // Pending requests are worked through soonest first; other lists show the newest first.
        String order = f != null && f.getStatus() == ReservationStatus.PENDING
                ? " ORDER BY r.start_at ASC, r.id ASC"
                : " ORDER BY r.start_at DESC, r.id DESC";
        return page(c, w, order, pageOf(f), size);
    }

    @Override
    public Page<Reservation> findByResource(Connection c, long resourceId, int page, int size) throws SQLException {
        Where w = new Where();
        w.and("r.resource_id = ?", resourceId);
        return page(c, w, " ORDER BY r.start_at DESC, r.id DESC", Math.max(1, page), size);
    }

    /**
     * PENDING and APPROVED reservations overlapping [from, to), oldest first. Kind is BOOKED (approved) or
     * PENDING; reservationId and userId are always filled and the label is the manager's view
     * ("full name: purpose"). The caller (S3 AvailabilityService) replaces kind, label and ids for viewers
     * who are not managers of the resource, as described in Shared Contract A.11.
     */
    @Override
    public List<TimeSlot> findActiveSlots(Connection c, long resourceId, LocalDateTime from, LocalDateTime to)
            throws SQLException {
        String sql = "SELECT r.id, r.user_id, r.start_at, r.end_at, r.status, r.purpose, u.full_name"
                + " FROM reservation r JOIN app_user u ON u.id = r.user_id"
                + " WHERE r.resource_id = ? AND " + ACTIVE + " AND r.start_at < ? AND r.end_at > ?"
                + " ORDER BY r.start_at, r.id";
        List<TimeSlot> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            ps.setObject(2, to);
            ps.setObject(3, from);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TimeSlot s = new TimeSlot();
                    s.setReservationId(rs.getLong("id"));
                    s.setUserId(rs.getLong("user_id"));
                    s.setStart(rs.getObject("start_at", LocalDateTime.class));
                    s.setEnd(rs.getObject("end_at", LocalDateTime.class));
                    boolean approved = ReservationStatus.APPROVED.name().equals(rs.getString("status"));
                    s.setKind(approved ? SlotKind.BOOKED : SlotKind.PENDING);
                    s.setLabel(rs.getString("full_name") + ": " + rs.getString("purpose"));
                    out.add(s);
                }
            }
        }
        return out;
    }

    @Override
    public int countActiveOverlapping(Connection c, long resourceId, LocalDateTime start, LocalDateTime end)
            throws SQLException {
        String sql = "SELECT count(*) FROM reservation r WHERE r.resource_id = ? AND " + ACTIVE
                + " AND r.start_at < ? AND r.end_at > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            ps.setObject(2, end);
            ps.setObject(3, start);
            return countOf(ps);
        }
    }

    @Override
    public int countActiveFuture(Connection c, long resourceId, LocalDateTime now) throws SQLException {
        String sql = "SELECT count(*) FROM reservation r WHERE r.resource_id = ? AND " + ACTIVE + " AND r.end_at > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, resourceId);
            ps.setObject(2, now);
            return countOf(ps);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void applyFilter(Where w, ReservationFilter f) {
        if (f == null) {
            return;
        }
        if (f.getStatus() != null) {
            w.and("r.status = ?", f.getStatus().name());
        }
        if (f.getResourceId() != null) {
            w.and("r.resource_id = ?", f.getResourceId());
        }
        if (f.getFrom() != null) {
            w.and("r.start_at >= ?", f.getFrom().atStartOfDay());
        }
        if (f.getTo() != null) {
            w.and("r.start_at < ?", f.getTo().plusDays(1).atStartOfDay());
        }
        if (f.getQ() != null && !f.getQ().isBlank()) {
            String like = "%" + escapeLike(f.getQ().trim()) + "%";
            w.and("(res.name ILIKE ? OR u.full_name ILIKE ? OR u.email ILIKE ?)", like, like, like);
        }
        // Upcoming = still holds a slot that has not ended; past/history = everything else.
        if (f.isUpcomingOnly()) {
            w.and(ACTIVE + " AND r.end_at > LOCALTIMESTAMP");
        }
        if (f.isPastOnly()) {
            w.and("NOT (" + ACTIVE + " AND r.end_at > LOCALTIMESTAMP)");
        }
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static int pageOf(ReservationFilter f) {
        return f == null ? 1 : Math.max(1, f.getPage());
    }

    private Page<Reservation> page(Connection c, Where w, String order, int page, int size) throws SQLException {
        long total;
        try (PreparedStatement ps = c.prepareStatement(FROM_FOR_COUNT + w.sql())) {
            w.bind(ps, 1);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getLong(1);
            }
        }
        List<Reservation> items = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + w.sql() + order + " LIMIT ? OFFSET ?")) {
            int i = w.bind(ps, 1);
            ps.setInt(i++, size);
            ps.setLong(i, (long) (page - 1) * size);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(map(rs));
                }
            }
        }
        return new Page<>(items, page, size, total);
    }

    private Optional<Reservation> findOne(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private static int countOf(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static Reservation map(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getLong("id"));
        r.setResourceId(rs.getLong("resource_id"));
        r.setResourceName(rs.getString("resource_name"));
        r.setResourceType(ResourceType.valueOf(rs.getString("resource_type")));
        r.setResourceLocation(rs.getString("resource_location"));
        r.setResourceDepartmentId(rs.getInt("resource_department_id"));
        r.setUserId(rs.getLong("user_id"));
        r.setUserFullName(rs.getString("user_full_name"));
        r.setUserEmail(rs.getString("user_email"));
        r.setStartAt(rs.getObject("start_at", LocalDateTime.class));
        r.setEndAt(rs.getObject("end_at", LocalDateTime.class));
        r.setPurposeType(PurposeType.valueOf(rs.getString("purpose_type")));
        r.setPurpose(rs.getString("purpose"));
        r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
        r.setRejectionReason(rs.getString("rejection_reason"));
        r.setVersion(rs.getInt("version"));
        r.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        r.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
        return r;
    }

    /** Collects "AND"-ed conditions with their ? parameters, in order. */
    private static final class Where {
        private final StringBuilder sql = new StringBuilder();
        private final List<Object> params = new ArrayList<>();

        void and(String condition, Object... values) {
            sql.append(sql.length() == 0 ? " WHERE (" : " AND (").append(condition).append(')');
            params.addAll(List.of(values));
        }

        String sql() {
            return sql.toString();
        }

        int bind(PreparedStatement ps, int index) throws SQLException {
            for (Object p : params) {
                ps.setObject(index++, p);
            }
            return index;
        }
    }
}
