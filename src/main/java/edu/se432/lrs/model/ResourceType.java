package edu.se432.lrs.model;

/** The four kinds of resource LabRes can reserve (course spec section 4). */
public enum ResourceType {
    LABORATORY("Laboratory"),
    COMPUTER_WORKSTATION("Computer Workstation"),
    SCIENTIFIC_EQUIPMENT("Scientific Equipment"),
    MEETING_ROOM("Meeting Room");

    private final String label;

    ResourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
