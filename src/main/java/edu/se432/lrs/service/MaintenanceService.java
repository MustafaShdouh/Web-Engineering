package edu.se432.lrs.service;

import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.SessionUser;

import java.time.LocalDateTime;
import java.util.List;

/** Scheduled maintenance management (owner S3). */
public interface MaintenanceService {

    MaintenanceWindow schedule(SessionUser actor, long resourceId, LocalDateTime start, LocalDateTime end, String reason);

    void cancel(SessionUser actor, long maintenanceId);

    List<MaintenanceWindow> listForResource(SessionUser actor, long resourceId, boolean includePast);
}