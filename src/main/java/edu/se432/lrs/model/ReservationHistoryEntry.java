package edu.se432.lrs.model;

import java.time.LocalDateTime;

/** One status change of a reservation (table reservation_history). fromStatus is null for the creation entry. */
public class ReservationHistoryEntry {

    private long id;
    private long reservationId;
    private ReservationStatus fromStatus;
    private ReservationStatus toStatus;
    private Long actorId;
    private String actorName;
    private String note;
    private LocalDateTime changedAt;

    public ReservationHistoryEntry() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getReservationId() {
        return reservationId;
    }

    public void setReservationId(long reservationId) {
        this.reservationId = reservationId;
    }

    public ReservationStatus getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(ReservationStatus fromStatus) {
        this.fromStatus = fromStatus;
    }

    public ReservationStatus getToStatus() {
        return toStatus;
    }

    public void setToStatus(ReservationStatus toStatus) {
        this.toStatus = toStatus;
    }

    public Long getActorId() {
        return actorId;
    }

    public void setActorId(Long actorId) {
        this.actorId = actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}

