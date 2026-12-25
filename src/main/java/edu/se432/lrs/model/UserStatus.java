package edu.se432.lrs.model;

/** A BLOCKED user cannot log in and is logged out on the next request. */
public enum UserStatus {
    ACTIVE("Active"),
    BLOCKED("Blocked");

    private final String label;

    UserStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
