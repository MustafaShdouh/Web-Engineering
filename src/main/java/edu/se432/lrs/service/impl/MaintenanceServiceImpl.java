package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.MaintenanceStatus;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.MaintenanceService;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MaintenanceServiceImpl implements MaintenanceService {
    private final Tx tx;
    private final MaintenanceDao maintenance;
    private final ResourceDao resources;
    private final ReservationDao reservations;

    public MaintenanceServiceImpl(
            Tx tx,
            MaintenanceDao maintenance,
            ResourceDao resources,
            ReservationDao reservations
    ) {
        this.tx = tx;
        this.maintenance = maintenance;
        this.resources = resources;
        this.reservations = reservations;
    }

    @Override
    public MaintenanceWindow schedule(
            SessionUser actor,
            long resourceId,
            LocalDateTime start,
            LocalDateTime end,
            String reason
    ) {
        LocalDateTime now = LocalDateTime.now();
        return tx.inTransaction(c -> {
            Resource resource = resources.lockForUpdate(c, resourceId)
                    .orElseThrow(() -> new NotFoundException("Resource not found."));
            if (!AccessPolicy.canManageResource(actor, resource)) {
                throw new NotFoundException("Resource not found.");
            }

            Map<String, String> errors = validate(start, end, reason, now);
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }

            if (end.getYear() > 9999) {
                throw new ValidationException("endDate", "Enter a valid date.");
            }

            int overlapping = reservations.countActiveOverlapping(c, resourceId, start, end);
            if (overlapping > 0) {
                throw new ConflictException(
                        "RESERVATIONS_EXIST",
                        overlapping + " active reservation(s) overlap this window. Cancel them first."
                );
            }

            MaintenanceWindow window = new MaintenanceWindow();
            window.setResourceId(resourceId);
            window.setResourceName(resource.getName());
            window.setStartAt(start);
            window.setEndAt(end);
            window.setReason(reason.trim());
            window.setStatus(MaintenanceStatus.SCHEDULED);
            window.setCreatedBy(actor.getId());
            window.setCreatedByName(actor.getFullName());
            window.setCreatedAt(now);

            long id;
            try {
                id = maintenance.insert(c, window);
            } catch (SQLException e) {
                if ("23P01".equals(e.getSQLState())) {
                    throw new ConflictException(
                            "OVERLAP",
                            "Another maintenance window is already scheduled during that time."
                    );
                }
                throw e;
            }

            return maintenance.findById(c, id).orElseGet(() -> {
                window.setId(id);
                return window;
            });
        });
    }

    @Override
    public void cancel(SessionUser actor, long maintenanceId) {
        tx.inTransaction(c -> {
            MaintenanceWindow existing = maintenance.findById(c, maintenanceId)
                    .orElseThrow(() -> new NotFoundException("Maintenance window not found."));

            Resource resource = resources.lockForUpdate(c, existing.getResourceId())
                    .orElseThrow(() -> new NotFoundException("Maintenance window not found."));
            if (!AccessPolicy.canManageResource(actor, resource)) {
                throw new NotFoundException("Maintenance window not found.");
            }
            if (existing.getStatus() != MaintenanceStatus.SCHEDULED || !maintenance.cancel(c, maintenanceId)) {
                throw new ConflictException("INVALID_STATE", "This maintenance window is already cancelled.");
            }
            return null;
        });
    }

    @Override
    public List<MaintenanceWindow> listForResource(SessionUser actor, long resourceId, boolean includePast) {
        return tx.readOnly(c -> {
            Resource resource = resources.findById(c, resourceId)
                    .orElseThrow(() -> new NotFoundException("Resource not found."));
            if (!AccessPolicy.canManageResource(actor, resource)) {
                throw new NotFoundException("Resource not found.");
            }
            return maintenance.findByResource(c, resourceId, includePast);
        });
    }

    private static Map<String, String> validate(
            LocalDateTime start,
            LocalDateTime end,
            String reason,
            LocalDateTime now
    ) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (start == null) {
            errors.put("startDate", "Start date and time are required.");
        } else {
            if (!isOnGrid(start)) {
                errors.put("startTime", "Times must be on a 15-minute boundary.");
            }
            if (!start.isAfter(now)) {
                String key = start.toLocalDate().isBefore(now.toLocalDate()) ? "startDate" : "startTime";
                errors.putIfAbsent(key, "Start time must be in the future.");
            }
        }

        if (end == null) {
            errors.put("endDate", "End date and time are required.");
        } else {
            if (!isOnGrid(end)) {
                errors.put("endTime", "Times must be on a 15-minute boundary.");
            }
            if (start != null && !end.isAfter(start)) {
                String key = end.toLocalDate().isBefore(start.toLocalDate()) ? "endDate" : "endTime";
                errors.putIfAbsent(key, "End time must be after start time.");
            }
        }

        String trimmed = (reason == null) ? "" : reason.trim();
        if (trimmed.length() < 3 || trimmed.length() > 255) {
            errors.put("reason", "Reason must be between 3 and 255 characters.");
        }

        return errors;
    }

    private static boolean isOnGrid(LocalDateTime dt) {
        return dt.getMinute() % 15 == 0 && dt.getSecond() == 0 && dt.getNano() == 0;
    }
}