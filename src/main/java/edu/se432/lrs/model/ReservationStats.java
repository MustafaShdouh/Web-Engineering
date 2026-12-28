package edu.se432.lrs.model;

import java.util.Map;

/**
 * Reservation statistics for a period. countsByStatus holds every status (0 if none);
 * approvalRate = (approved + completed) / (approved + completed + rejected) * 100.
 */
public class ReservationStats {

    private Map<ReservationStatus, Long> countsByStatus;
    private long total;
    private double approvalRate;
    private double averageDurationHours;

    public Map<ReservationStatus, Long> getCountsByStatus() {
        return countsByStatus;
    }

    public void setCountsByStatus(Map<ReservationStatus, Long> countsByStatus) {
        this.countsByStatus = countsByStatus;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public double getApprovalRate() {
        return approvalRate;
    }

    public void setApprovalRate(double approvalRate) {
        this.approvalRate = approvalRate;
    }

    public double getAverageDurationHours() {
        return averageDurationHours;
    }

    public void setAverageDurationHours(double averageDurationHours) {
        this.averageDurationHours = averageDurationHours;
    }
}
