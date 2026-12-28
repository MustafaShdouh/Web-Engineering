package edu.se432.lrs.model;

/** Status of a resource. Only AVAILABLE resources accept new reservations. */
public enum ResourceStatus {
    AVAILABLE("Available"),
    UNAVAILABLE("Unavailable"),
    UNDER_MAINTENANCE("Under Maintenance"),
    INACTIVE("Inactive");

    private final String label;

    ResourceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
