package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.MaintenanceService;

import java.time.LocalDateTime;
import java.util.List;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Role;

import java.util.LinkedHashMap;
import java.util.Map;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.model.MaintenanceStatus;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.security.AccessPolicy;

/** Maintenance service implementation (owner S3). */
public class MaintenanceServiceImpl implements MaintenanceService {

    private final Tx tx;
    private final MaintenanceDao maintenance;
    private final ResourceDao resources;
    private final ReservationDao reservations;

    public MaintenanceServiceImpl(Tx tx, MaintenanceDao maintenance, ResourceDao resources,
                                  ReservationDao reservations) {
        this.tx = tx;
        this.maintenance = maintenance;
        this.resources = resources;
        this.reservations = reservations;
    }

    @Override
    public MaintenanceWindow schedule(SessionUser actor, long resourceId, LocalDateTime start,
                                      LocalDateTime end, String reason) {
          requireManager(actor);
        validateSchedule(resourceId, start, end, reason);
        String trimmedReason = reason.trim();                              
       try {
            return tx.inTransaction(c -> {
                // 1. Lock the resource row first (Shared Contract A.8) & check department scope.
                Resource resource = resources.lockForUpdate(c, resourceId)
                        .filter(r -> AccessPolicy.canManageResource(actor, r))
                        .orElseThrow(() -> new NotFoundException("Resource"));

                // 2. Refuse if any PENDING or APPROVED reservations overlap [start, end).
                int overlapping = reservations.countActiveOverlapping(c, resource.getId(), start, end);
                if (overlapping > 0) {
                    throw new ConflictException(
                            "HAS_RESERVATIONS",
                            "Cannot schedule maintenance: " + overlapping
                                    + " active reservation(s) overlap this time.");
                }

                // 3. Insert the scheduled maintenance window.
                MaintenanceWindow m = new MaintenanceWindow();
                m.setResourceId(resource.getId());
                m.setStartAt(start);
                m.setEndAt(end);
                m.setReason(trimmedReason);
                m.setStatus(MaintenanceStatus.SCHEDULED);
                m.setCreatedBy(actor.getId());
                long id = maintenance.insert(c, m);

                // 4. Reload so DB-generated fields (createdAt, resourceName, createdByName) are populated.
                return maintenance.findById(c, id)
                        .orElseThrow(() -> new NotFoundException("Maintenance window"));
            });
        } catch (ConflictException e) {
            if ("OVERLAP".equals(e.getCode())) {
                throw new ConflictException("OVERLAP", "Another maintenance window already overlaps this time.");
            }
            throw e;
        }

    }

    @Override
    public void cancel(SessionUser actor, long maintenanceId) {
       requireManager(actor);
        tx.inTransaction(c -> {
            MaintenanceWindow mw = maintenance.findById(c, maintenanceId)
                    .orElseThrow(() -> new NotFoundException("Maintenance window"));

            // Lock the resource row first (Shared Contract A.8) & verify department scope.
            resources.lockForUpdate(c, mw.getResourceId())
                    .filter(r -> AccessPolicy.canManageResource(actor, r))
                    .orElseThrow(() -> new NotFoundException("Maintenance window"));

            // JdbcMaintenanceDao.cancel only updates rows where status = 'SCHEDULED'.
            if (!maintenance.cancel(c, mw.getId())) {
                throw new ConflictException(
                        "INVALID_STATE",
                        "Only scheduled maintenance windows can be cancelled.");
            }
            return null;
        });
    }

    @Override
    public List<MaintenanceWindow> listForResource(SessionUser actor, long resourceId, boolean includePast) {
        requireManager(actor);
        return tx.readOnly(c -> {
            Resource resource = resources.findById(c, resourceId)
                    .filter(r -> AccessPolicy.canManageResource(actor, r))
                    .orElseThrow(() -> new NotFoundException("Resource"));

            return maintenance.findByResource(c, resource.getId(), includePast);
        });
    }

    private static boolean isManager(SessionUser actor) {
        return actor != null && actor.hasRole(Role.LAB_ADMIN, Role.SYS_ADMIN);
    }

    private static void requireManager(SessionUser actor) {
        if (!isManager(actor)) {
            throw new ForbiddenException("Only administrators can manage maintenance windows.");
        }
    }

    private static void validateSchedule(long resourceId, LocalDateTime start, LocalDateTime end, String reason) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (resourceId <= 0) {
            errors.put("resourceId", "Choose a resource.");
        }
        if (start == null) {
            errors.put("start", "Choose a start time.");
        }
        if (end == null) {
            errors.put("end", "Choose an end time.");
        } else if (start != null && !end.isAfter(start)) {
            errors.put("end", "End time must be after start time.");
        }
        String text = reason == null ? "" : reason.trim();
        if (text.length() < 3 || text.length() > 255) {
            errors.put("reason", "Give a reason of 3 to 255 characters.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}