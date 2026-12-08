package edu.se432.lrs.model;

public enum MaintenanceStatus {
    SCHEDULED("Scheduled"),
    CANCELLED("Cancelled");

    private final String label;

    MaintenanceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}