package edu.se432.lrs.model;

/** Status of a reservation (Shared Contract A.8 state machine). */
public enum ReservationStatus {
    PENDING("Pending Approval"), APPROVED("Approved"), REJECTED("Rejected"),
    CANCELLED("Cancelled"), COMPLETED("Completed");

    private final String label;

    ReservationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
