package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SlotKind;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.TimeSlot;
import edu.se432.lrs.model.Verdict;
import edu.se432.lrs.rules.ReservationRules;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.AvailabilityService;
import edu.se432.lrs.service.SettingsService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class AvailabilityServiceImpl implements AvailabilityService {
    private final Tx tx;
    private final ResourceDao resources;
    private final ReservationDao reservations;
    private final MaintenanceDao maintenance;
    private final TrainingDao training;
    private final SettingsService settings;

    public AvailabilityServiceImpl(
            Tx tx,
            ResourceDao resources,
            ReservationDao reservations,
            MaintenanceDao maintenance,
            TrainingDao training,
            SettingsService settings
    ) {
        this.tx = tx;
        this.resources = resources;
        this.reservations = reservations;
        this.maintenance = maintenance;
        this.training = training;
        this.settings = settings;
    }

    @Override
    public AvailabilityResult check(SessionUser user, long resourceId, LocalDateTime start, LocalDateTime end) {
        SystemSettings currentSettings = settings.get();
        LocalDateTime now = LocalDateTime.now();

        return tx.readOnly(c -> {
            Resource resource = resources.findById(c, resourceId)
                    .orElseThrow(() -> new NotFoundException("Resource not found."));
            boolean hasTraining = user != null
                    && resource.isRequiresTraining()
                    && training.exists(c, user.getId(), resourceId);
            if (!AccessPolicy.canView(user, resource, hasTraining)) {
                throw new NotFoundException("Resource not found.");
            }

            Verdict verdict = ReservationRules.check(resource, start, end, currentSettings, now);
            if (verdict != Verdict.OK) {
                return toResult(verdict);
            }
            if (maintenance.existsOverlapping(c, resourceId, start, end)) {
                return toResult(Verdict.MAINTENANCE);
            }
            if (reservations.countActiveOverlapping(c, resourceId, start, end) > 0) {
                return toResult(Verdict.OVERLAP);
            }
            return toResult(Verdict.OK);
        });
    }

    @Override
    public List<TimeSlot> slots(SessionUser user, long resourceId, LocalDate from, int days) {
        if (from == null) {
            throw new ValidationException("from", "Start date is required.");
        }
        if (from.getYear() < 1 || from.getYear() > 9999) {
            throw new ValidationException("from", "Enter a valid date.");
        }
        if (days < 1 || days > 14) {
            throw new ValidationException("days", "Days must be between 1 and 14.");
        }

        LocalDateTime fromAt = from.atStartOfDay();
        LocalDateTime toAt = from.plusDays(days).atStartOfDay();

        return tx.readOnly(c -> {
            Resource resource = resources.findById(c, resourceId)
                    .orElseThrow(() -> new NotFoundException("Resource not found."));
            boolean hasTraining = user != null
                    && resource.isRequiresTraining()
                    && training.exists(c, user.getId(), resourceId);
            if (!AccessPolicy.canView(user, resource, hasTraining)) {
                throw new NotFoundException("Resource not found.");
            }

            boolean manager = AccessPolicy.canManageResource(user, resource);
            List<TimeSlot> reservationSlots = reservations.findActiveSlots(c, resourceId, fromAt, toAt);
            List<TimeSlot> maintenanceSlots = maintenance.findSlots(c, resourceId, fromAt, toAt);

            List<TimeSlot> combined = new ArrayList<>(reservationSlots.size() + maintenanceSlots.size());
            for (TimeSlot slot : reservationSlots) {
                if (!manager) {
                    boolean mine = user != null && Objects.equals(slot.getUserId(), user.getId());
                    if (mine) {
                        String label = (slot.getKind() == SlotKind.PENDING)
                                ? "My reservation (Pending Approval)"
                                : "My reservation (Approved)";
                        slot.setKind(SlotKind.MINE);
                        slot.setLabel(label);
                    } else {
                        if (slot.getKind() == SlotKind.PENDING) {
                            slot.setLabel("Requested");
                        } else {
                            slot.setKind(SlotKind.BOOKED);
                            slot.setLabel("Booked");
                        }
                        slot.setReservationId(null);
                        slot.setUserId(null);
                    }
                }
                combined.add(slot);
            }

            combined.addAll(maintenanceSlots);
            combined.sort(Comparator.comparing(TimeSlot::getStart).thenComparing(TimeSlot::getEnd));
            return combined;
        });
    }

    private static AvailabilityResult toResult(Verdict verdict) {
        AvailabilityResult result = new AvailabilityResult();
        result.setAvailable(verdict == Verdict.OK);
        result.setVerdict(verdict);
        result.setMessage(verdict.getLabel());
        return result;
    }
}