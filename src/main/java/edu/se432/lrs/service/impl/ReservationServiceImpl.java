package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.PurposeType;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.ReservationStatus;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.Verdict;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.service.SettingsService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reservation workflow (S4).
 *
 * <p>Double booking is prevented by two things working together, never by a "is it free?" query:
 * <ol>
 *   <li>{@code ResourceDao.lockForUpdate} takes a row lock on the resource, so all changes to the
 *       reservations of one resource are serialised (Shared Contract A.8, locking order);</li>
 *   <li>the {@code ex_reservation_overlap} EXCLUDE constraint rejects any overlapping PENDING/APPROVED
 *       row with SQLSTATE 23P01, which {@code SqlErrors} turns into {@code ConflictException("OVERLAP")}.</li>
 * </ol>
 * Every status change writes its history row in the same transaction.
 */
public class ReservationServiceImpl implements ReservationService {

    static final int PAGE_SIZE = 20;
    static final String STALE_MESSAGE = "This reservation was changed by someone else. Reload and try again.";

    private static final Set<ReservationStatus> ACTIVE = EnumSet.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

    private final Tx tx;
    private final ReservationDao reservations;
    private final ReservationHistoryDao history;
    private final ResourceDao resources;
    private final MaintenanceDao maintenance;
    private final TrainingDao training;
    private final SettingsService settings;

    public ReservationServiceImpl(Tx tx, ReservationDao reservations, ReservationHistoryDao history,
                                  ResourceDao resources, MaintenanceDao maintenance, TrainingDao training,
                                  SettingsService settings) {
        this.tx = tx;
        this.reservations = reservations;
        this.history = history;
        this.resources = resources;
        this.maintenance = maintenance;
        this.training = training;
        this.settings = settings;
    }

    // ================================================================== create

    @Override
    public Reservation create(SessionUser user, ReservationRequest req) {
        // 1. Validate the request fields.
        validate(user, req);
        LocalDateTime start = req.getDate().atTime(req.getStartTime());
        LocalDateTime end = req.getDate().atTime(req.getEndTime());
        String purpose = req.getPurpose().trim();
        // Read before the transaction so we never hold two pooled connections at once.
        SystemSettings rules = settings.get();

        try {
            return tx.inTransaction(c -> {
                // 2. Lock the resource row: serialises every booking of this resource.
                Resource resource = resources.lockForUpdate(c, req.getResourceId())
                        .orElseThrow(() -> new NotFoundException("Resource"));

                // 3. May this user reserve it?
                boolean trained = training.exists(c, user.getId(), resource.getId());
                if (!AccessPolicy.canReserve(user, resource, trained)) {
                    if (!AccessPolicy.canView(user, resource, trained)) {
                        throw new NotFoundException("Resource");
                    }
                    throw new ForbiddenException(whyNotReservable(user, resource, trained));
                }

                // 4. Time rules (grid, past, ahead, length, status, hours).
                Verdict verdict = ReservationRules.check(resource, start, end, rules, LocalDateTime.now());
                if (verdict != Verdict.OK) {
                    throw new ConflictException("RULE", verdict.getLabel());
                }

                // 5. Scheduled maintenance.
                if (maintenance.existsOverlapping(c, resource.getId(), start, end)) {
                    throw new ConflictException("MAINTENANCE", Verdict.MAINTENANCE.getLabel());
                }

                // 6. Insert; the EXCLUDE constraint raises 23P01 -> ConflictException("OVERLAP").
                Reservation r = new Reservation();
                r.setResourceId(resource.getId());
                r.setUserId(user.getId());
                r.setStartAt(start);
                r.setEndAt(end);
                r.setPurposeType(req.getPurposeType());
                r.setPurpose(purpose);
                long id = reservations.insert(c, r);

                // 7. Creation history entry.
                history.insert(c, id, null, ReservationStatus.PENDING, user.getId(), null);

                return reservations.findById(c, id).orElseThrow(() -> new NotFoundException("Reservation"));
            });
        } catch (ConflictException e) {
            if ("OVERLAP".equals(e.getCode())) {
                throw new ConflictException("OVERLAP", Verdict.OVERLAP.getLabel());
            }
            throw e;
        }
    }

    private static void validate(SessionUser user, ReservationRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req == null) {
            throw new ValidationException("resourceId", "Choose a resource.");
        }
        if (req.getResourceId() <= 0) {
            errors.put("resourceId", "Choose a resource.");
        }
        if (req.getDate() == null) {
            errors.put("date", "Choose a date.");
        }
        if (req.getStartTime() == null) {
            errors.put("startTime", "Choose a start time.");
        }
        if (req.getEndTime() == null) {
            errors.put("endTime", "Choose an end time.");
        } else if (req.getStartTime() != null && !req.getEndTime().isAfter(req.getStartTime())) {
            errors.put("endTime", Verdict.INVALID_RANGE.getLabel());
        }
        Set<PurposeType> allowed = allowedPurposeTypes(user.getRole());
        if (req.getPurposeType() == null) {
            errors.put("purposeType", "Choose a purpose type.");
        } else if (allowed != null && !allowed.contains(req.getPurposeType())) {
            errors.put("purposeType", "This purpose type is not allowed for your account.");
        }
        String purpose = req.getPurpose() == null ? "" : req.getPurpose().trim();
        if (purpose.length() < 3 || purpose.length() > 255) {
            errors.put("purpose", "Describe the purpose in 3 to 255 characters.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    /**
     * Purpose types allowed per role (Shared Contract A.8). Administrators do not book at all; for them the
     * rule is skipped here and the access check refuses the request with ForbiddenException.
     */
    private static Set<PurposeType> allowedPurposeTypes(Role role) {
        return switch (role) {
            case STUDENT -> EnumSet.of(PurposeType.COURSEWORK, PurposeType.RESEARCH);
            case FACULTY -> EnumSet.of(PurposeType.RESEARCH, PurposeType.TEACHING);
            default -> null;
        };
    }

    private static String whyNotReservable(SessionUser user, Resource r, boolean trained) {
        if (!user.hasRole(Role.STUDENT, Role.FACULTY)) {
            return "Administrators cannot make reservations.";
        }
        if (r.getStatus() != ResourceStatus.AVAILABLE) {
            return Verdict.RESOURCE_NOT_AVAILABLE.getLabel();
        }
        if (r.isRequiresTraining() && !trained) {
            return "This equipment requires a training authorization.";
        }
        return "You cannot reserve this resource.";
    }

    // ================================================================== owner side

    @Override
    public void cancelByUser(SessionUser user, long reservationId) {
        tx.inTransaction(c -> {
            Reservation r = reservations.findById(c, reservationId)
                    .filter(x -> AccessPolicy.ownsReservation(user, x))
                    .orElseThrow(() -> new NotFoundException("Reservation"));
            r = lockInOrder(c, r);

            if (!ACTIVE.contains(r.getStatus())) {
                throw invalidState("Only pending or approved reservations can be cancelled.");
            }
            if (!LocalDateTime.now().isBefore(r.getStartAt())) {
                throw invalidState("A reservation that has already started cannot be cancelled.");
            }
            change(c, r, r.getVersion(), ReservationStatus.CANCELLED, null, user.getId(), "Cancelled by user");
            return null;
        });
    }

    @Override
    public Reservation getForUser(SessionUser user, long id) {
        return tx.readOnly(c -> visible(c, user, id));
    }

    @Override
    public List<ReservationHistoryEntry> history(SessionUser user, long id) {
        return tx.readOnly(c -> {
            visible(c, user, id);
            return history.findByReservation(c, id);
        });
    }

    @Override
    public Page<Reservation> listMine(SessionUser user, ReservationFilter f) {
        ReservationFilter filter = f == null ? new ReservationFilter() : f;
        return tx.readOnly(c -> reservations.findByUser(c, user.getId(), filter, PAGE_SIZE));
    }

    // ================================================================== manager side

    @Override
    public Page<Reservation> listManaged(SessionUser actor, ReservationFilter f) {
        requireManager(actor);
        ReservationFilter filter = f == null ? new ReservationFilter() : f;
        Integer scope = AccessPolicy.managedScope(actor);
        return tx.readOnly(c -> reservations.findForManagement(c, scope, filter, PAGE_SIZE));
    }

    @Override
    public Page<Reservation> listForResource(SessionUser actor, long resourceId, int page) {
        return tx.readOnly(c -> {
            Resource resource = resources.findById(c, resourceId)
                    .filter(r -> isManager(actor) && AccessPolicy.canManageResource(actor, r))
                    .orElseThrow(() -> new NotFoundException("Resource"));
            return reservations.findByResource(c, resource.getId(), Math.max(1, page), PAGE_SIZE);
        });
    }

    @Override
    public void approve(SessionUser actor, long id, int version) {
        manage(actor, id, version, r -> {
            if (r.getStatus() != ReservationStatus.PENDING) {
                throw invalidState("Only pending reservations can be approved.");
            }
            if (!r.getStartAt().isAfter(LocalDateTime.now())) {
                throw invalidState("A reservation that has already started cannot be approved.");
            }
        }, ReservationStatus.APPROVED, null, null);
    }

    @Override
    public void reject(SessionUser actor, long id, int version, String reason) {
        String text = requireReason(reason);
        manage(actor, id, version, r -> {
            if (r.getStatus() != ReservationStatus.PENDING) {
                throw invalidState("Only pending reservations can be rejected.");
            }
        }, ReservationStatus.REJECTED, text, text);
    }

    @Override
    public void complete(SessionUser actor, long id, int version) {
        manage(actor, id, version, r -> {
            if (r.getStatus() != ReservationStatus.APPROVED) {
                throw invalidState("Only approved reservations can be marked as completed.");
            }
            if (r.getEndAt().isAfter(LocalDateTime.now())) {
                throw invalidState("A reservation can be marked as completed only after it has ended.");
            }
        }, ReservationStatus.COMPLETED, null, null);
    }

    @Override
    public void cancelByAdmin(SessionUser actor, long id, int version, String reason) {
        String text = requireReason(reason);
        manage(actor, id, version, r -> {
            if (!ACTIVE.contains(r.getStatus())) {
                throw invalidState("Only pending or approved reservations can be cancelled.");
            }
            if (!LocalDateTime.now().isBefore(r.getEndAt())) {
                throw invalidState("A reservation that has already ended cannot be cancelled.");
            }
        }, ReservationStatus.CANCELLED, null, text);
    }

    /** A state machine guard: throws ConflictException("INVALID_STATE") when the transition is not allowed. */
    @FunctionalInterface
    private interface Guard {
        void check(Reservation r);
    }

    /**
     * One manager action in one transaction: lock (resource, then reservation), scope check (404 outside),
     * version check (STALE), state machine check (INVALID_STATE), versioned update, history row.
     * The version is compared before the state so that two admins acting on the same request see
     * "changed by someone else" rather than a confusing state message.
     */
    private void manage(SessionUser actor, long id, int version, Guard guard,
                        ReservationStatus to, String rejectionReason, String note) {
        tx.inTransaction(c -> {
            Reservation r = reservations.findById(c, id)
                    .filter(x -> manages(actor, x))
                    .orElseThrow(() -> new NotFoundException("Reservation"));
            r = lockInOrder(c, r);
            if (r.getVersion() != version) {
                throw new ConflictException("STALE", STALE_MESSAGE);
            }
            guard.check(r);
            change(c, r, version, to, rejectionReason, actor.getId(), note);
            return null;
        });
    }

    // ================================================================== helpers

    /**
     * Locking order of Shared Contract A.8: the resource row first, then the reservation row.
     * Returns the reservation as read under the lock.
     */
    private Reservation lockInOrder(Connection c, Reservation unlocked) throws SQLException {
        resources.lockForUpdate(c, unlocked.getResourceId());
        return reservations.lockById(c, unlocked.getId())
                .orElseThrow(() -> new NotFoundException("Reservation"));
    }

    private void change(Connection c, Reservation r, int version, ReservationStatus to,
                        String rejectionReason, long actorId, String note) throws SQLException {
        if (!reservations.updateStatus(c, r.getId(), version, to, rejectionReason)) {
            throw new ConflictException("STALE", STALE_MESSAGE);
        }
        history.insert(c, r.getId(), r.getStatus(), to, actorId, note);
    }

    /** Owner or manager of the resource's department; anyone else gets 404 so ids cannot be probed. */
    private Reservation visible(Connection c, SessionUser user, long id) throws SQLException {
        return reservations.findById(c, id)
                .filter(r -> AccessPolicy.ownsReservation(user, r) || manages(user, r))
                .orElseThrow(() -> new NotFoundException("Reservation"));
    }

    private static boolean manages(SessionUser actor, Reservation r) {
        return isManager(actor) && AccessPolicy.canManageDepartment(actor, r.getResourceDepartmentId());
    }

    private static boolean isManager(SessionUser actor) {
        return actor != null && actor.hasRole(Role.LAB_ADMIN, Role.SYS_ADMIN);
    }

    private static void requireManager(SessionUser actor) {
        if (!isManager(actor)) {
            throw new ForbiddenException("Only administrators can manage reservations.");
        }
    }

    private static String requireReason(String reason) {
        String text = reason == null ? "" : reason.trim();
        if (text.length() < 3 || text.length() > 500) {
            throw new ValidationException("reason", "Give a reason of 3 to 500 characters.");
        }
        return text;
    }

    private static ConflictException invalidState(String message) {
        return new ConflictException("INVALID_STATE", message);
    }
}
