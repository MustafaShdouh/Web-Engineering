package edu.se432.lrs.model;

/** One line of the utilization table on the statistics page. */
public class UtilizationRow {

    private long resourceId;
    private String resourceName;
    private ResourceType resourceType;
    private long reservationCount;
    private double reservedHours;
    private double openHours;
    private double utilizationPercent;

    public long getResourceId() {
        return resourceId;
    }

    public void setResourceId(long resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public void setResourceType(ResourceType resourceType) {
        this.resourceType = resourceType;
    }

    public long getReservationCount() {
        return reservationCount;
    }

    public void setReservationCount(long reservationCount) {
        this.reservationCount = reservationCount;
    }

    public double getReservedHours() {
        return reservedHours;
    }

    public void setReservedHours(double reservedHours) {
        this.reservedHours = reservedHours;
    }

    public double getOpenHours() {
        return openHours;
    }

    public void setOpenHours(double openHours) {
        this.openHours = openHours;
    }

    public double getUtilizationPercent() {
        return utilizationPercent;
    }

    public void setUtilizationPercent(double utilizationPercent) {
        this.utilizationPercent = utilizationPercent;
    }
}
