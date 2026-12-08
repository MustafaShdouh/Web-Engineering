package edu.se432.lrs.model;

public enum Verdict {
    OK("Available"),
    INVALID_RANGE("End time must be after start time"),
    OFF_GRID("Times must be on a 15-minute boundary"),
    IN_PAST("That time has already passed"),
    TOO_FAR_AHEAD("Too far in the future"),
    TOO_LONG("Longer than the maximum reservation length"),
    OUTSIDE_HOURS("Outside the resource's operating hours"),
    RESOURCE_NOT_AVAILABLE("This resource is not currently available"),
    MAINTENANCE("Maintenance is scheduled at that time"),
    OVERLAP("Already reserved at that time");

    private final String label;

    Verdict(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}