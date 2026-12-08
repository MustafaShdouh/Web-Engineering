package edu.se432.lrs.service;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationFilter;
import edu.se432.lrs.model.ReservationHistoryEntry;
import edu.se432.lrs.model.ReservationRequest;
import edu.se432.lrs.model.SessionUser;

import java.util.List;

/** Reservation workflow (owner S4): requests, cancellation and the approval state machine. */
public interface ReservationService {

    /** Validation, Forbidden, Conflict(RULE | MAINTENANCE | OVERLAP). Used by S3's race test. */
    Reservation create(SessionUser user, ReservationRequest req);

    /** Forbidden, Conflict(INVALID_STATE). */
    void cancelByUser(SessionUser user, long reservationId);

    /** Owner or manager; else NotFound. */
    Reservation getForUser(SessionUser user, long id);

    List<ReservationHistoryEntry> history(SessionUser user, long id);

    Page<Reservation> listMine(SessionUser user, ReservationFilter f);

    Page<Reservation> listManaged(SessionUser actor, ReservationFilter f);

    /** Used by S2's resource history page. */
    Page<Reservation> listForResource(SessionUser actor, long resourceId, int page);

    /** Conflict(INVALID_STATE | STALE). */
    void approve(SessionUser actor, long id, int version);

    /** Validation("reason"). */
    void reject(SessionUser actor, long id, int version, String reason);

    void complete(SessionUser actor, long id, int version);

    void cancelByAdmin(SessionUser actor, long id, int version, String reason);
}
