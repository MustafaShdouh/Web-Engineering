package edu.se432.lrs.model;

import java.util.LinkedHashMap;

/** A laboratory resource (course spec section 4). */
public class Laboratory extends Resource {

    private String labNumber;
    private String supervisor;
    private int availableWorkstations;
    private String supportedActivities;

    @Override
    public ResourceType getType() {
        return ResourceType.LABORATORY;
    }

    @Override
    public LinkedHashMap<String, String> getSpecificAttributes() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        m.put("Laboratory number", labNumber);
        m.put("Supervisor", supervisor);
        m.put("Available workstations", String.valueOf(availableWorkstations));
        m.put("Supported activities", supportedActivities);
        return m;
    }

    public String getLabNumber() {
        return labNumber;
    }

    public void setLabNumber(String labNumber) {
        this.labNumber = labNumber;
    }

    public String getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(String supervisor) {
        this.supervisor = supervisor;
    }

    public int getAvailableWorkstations() {
        return availableWorkstations;
    }

    public void setAvailableWorkstations(int availableWorkstations) {
        this.availableWorkstations = availableWorkstations;
    }

    public String getSupportedActivities() {
        return supportedActivities;
    }

    public void setSupportedActivities(String supportedActivities) {
        this.supportedActivities = supportedActivities;
    }
}
