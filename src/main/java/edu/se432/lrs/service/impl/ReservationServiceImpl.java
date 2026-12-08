package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.service.SettingsService;

import java.util.List;

/** M0b placeholder: constructor per Shared Contract A.7; the workflow is implemented in the next step. */
public class ReservationServiceImpl implements ReservationService {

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

    @Override
    public Reservation create(SessionUser user, ReservationRequest req) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public void cancelByUser(SessionUser user, long reservationId) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public Reservation getForUser(SessionUser user, long id) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public List<ReservationHistoryEntry> history(SessionUser user, long id) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public Page<Reservation> listMine(SessionUser user, ReservationFilter f) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public Page<Reservation> listManaged(SessionUser actor, ReservationFilter f) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public Page<Reservation> listForResource(SessionUser actor, long resourceId, int page) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public void approve(SessionUser actor, long id, int version) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public void reject(SessionUser actor, long id, int version, String reason) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public void complete(SessionUser actor, long id, int version) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }

    @Override
    public void cancelByAdmin(SessionUser actor, long id, int version, String reason) {
        throw new UnsupportedOperationException("S4: not implemented yet");
    }
}
