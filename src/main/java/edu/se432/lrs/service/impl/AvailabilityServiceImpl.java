package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.TimeSlot;
import edu.se432.lrs.service.AvailabilityService;
import edu.se432.lrs.service.SettingsService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.Verdict;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.security.AccessPolicy;

import java.sql.Connection;
import java.sql.SQLException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SlotKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;

/** Availability service implementation (owner S3). */
public class AvailabilityServiceImpl implements AvailabilityService {

    private final Tx tx;
    private final ResourceDao resources;
    private final ReservationDao reservations;
    private final MaintenanceDao maintenance;
    private final TrainingDao training;
    private final SettingsService settings;

    public AvailabilityServiceImpl(Tx tx, ResourceDao resources, ReservationDao reservations,
                                   MaintenanceDao maintenance, TrainingDao training, SettingsService settings) {
        this.tx = tx;
        this.resources = resources;
        this.reservations = reservations;
        this.maintenance = maintenance;
        this.training = training;
        this.settings = settings;
    }

    @Override
    public AvailabilityResult check(SessionUser user, long resourceId, LocalDateTime start, LocalDateTime end) {
       // Read settings before opening the transaction so we never hold two pooled connections at once.
        SystemSettings rules = settings.get();

        return tx.readOnly(c -> {
            Resource resource = findVisibleResource(c, user, resourceId);

            // 1. Check time grid, past/horizon/length, resource status, and operating hours.
            Verdict verdict = ReservationRules.check(resource, start, end, rules, LocalDateTime.now());
            if (verdict != Verdict.OK) {
                return result(verdict);
            }

            // 2. Check scheduled maintenance windows.
            if (maintenance.existsOverlapping(c, resource.getId(), start, end)) {
                return result(Verdict.MAINTENANCE);
            }

            // 3. Check existing PENDING/APPROVED reservations.
            if (reservations.countActiveOverlapping(c, resource.getId(), start, end) > 0) {
                return result(Verdict.OVERLAP);
            }

            return result(Verdict.OK);
        });
    }

    @Override
    public List<TimeSlot> slots(SessionUser user, long resourceId, LocalDate from, int days) {
       if (from == null) {
            throw new ValidationException("from", "Choose a start date.");
        }
        if (days < 1 || days > 31) {
            throw new ValidationException("days", "Days must be between 1 and 31.");
        }

        LocalDateTime rangeStart = from.atStartOfDay();
        LocalDateTime rangeEnd = from.plusDays(days).atStartOfDay();

        return tx.readOnly(c -> {
            Resource resource = findVisibleResource(c, user, resourceId);
            boolean manager = user != null
                    && user.hasRole(Role.LAB_ADMIN, Role.SYS_ADMIN)
                    && AccessPolicy.canManageResource(user, resource);

            List<TimeSlot> active = reservations.findActiveSlots(c, resource.getId(), rangeStart, rangeEnd);
            if (!manager) {
                for (TimeSlot slot : active) {
                    boolean mine = user != null && Objects.equals(user.getId(), slot.getUserId());
                    if (mine) {
                        boolean wasPending = slot.getKind() == SlotKind.PENDING;
                        slot.setKind(SlotKind.MINE);
                        slot.setLabel(wasPending ? "My reservation (pending)" : "My reservation");
                    } else {
                        slot.setKind(SlotKind.BOOKED);
                        slot.setReservationId(null);
                        slot.setUserId(null);
                        slot.setLabel("Booked");
                    }
                }
            }

            List<TimeSlot> maint = maintenance.findSlots(c, resource.getId(), rangeStart, rangeEnd);

            List<TimeSlot> merged = new ArrayList<>(active.size() + maint.size());
            merged.addAll(active);
            merged.addAll(maint);
            merged.sort(Comparator.comparing(TimeSlot::getStart).thenComparing(TimeSlot::getEnd));
            return merged;
        });
    }
    private Resource findVisibleResource(Connection c, SessionUser user, long resourceId) throws SQLException {
        Resource resource = resources.findById(c, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource"));
        boolean trained = user != null && training.exists(c, user.getId(), resource.getId());
        if (!AccessPolicy.canView(user, resource, trained)) {
            throw new NotFoundException("Resource");
        }
        return resource;
    }

    private static AvailabilityResult result(Verdict verdict) {
        AvailabilityResult out = new AvailabilityResult();
        out.setAvailable(verdict == Verdict.OK);
        out.setVerdict(verdict);
        out.setMessage(verdict.getLabel());
        return out;
    }
}