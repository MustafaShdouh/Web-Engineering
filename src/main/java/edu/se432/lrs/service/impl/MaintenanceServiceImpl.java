package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.MaintenanceWindow;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.MaintenanceService;

import java.time.LocalDateTime;
import java.util.List;

/** Maintenance service implementation (owner S3). */
public class MaintenanceServiceImpl implements MaintenanceService {

    private final Tx tx;
    private final MaintenanceDao maintenance;
    private final ResourceDao resources;
    private final ReservationDao reservations;
    private final ReservationHistoryDao history;

    public MaintenanceServiceImpl(Tx tx, MaintenanceDao maintenance, ResourceDao resources,
                                  ReservationDao reservations, ReservationHistoryDao history) {
        this.tx = tx;
        this.maintenance = maintenance;
        this.resources = resources;
        this.reservations = reservations;
        this.history = history;
    }

    @Override
    public MaintenanceWindow schedule(SessionUser actor, long resourceId, LocalDateTime start,
                                      LocalDateTime end, String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void cancel(SessionUser actor, long maintenanceId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<MaintenanceWindow> listForResource(SessionUser actor, long resourceId, boolean includePast) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}