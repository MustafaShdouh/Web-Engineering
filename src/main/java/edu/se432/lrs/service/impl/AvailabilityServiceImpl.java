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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<TimeSlot> slots(SessionUser user, long resourceId, LocalDate from, int days) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}