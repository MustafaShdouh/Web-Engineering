package edu.se432.lrs.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

/** The single row of system_settings. updatedAt is read-only: the database sets it on save. */
public class SystemSettings {

    private int maxReservationMinutes;
    private int maxDaysAhead;
    private LocalTime defaultOpenTime;
    private LocalTime defaultCloseTime;
    private LocalDateTime updatedAt;

    public int getMaxReservationMinutes() {
        return maxReservationMinutes;
    }

    public void setMaxReservationMinutes(int maxReservationMinutes) {
        this.maxReservationMinutes = maxReservationMinutes;
    }

    public int getMaxDaysAhead() {
        return maxDaysAhead;
    }

    public void setMaxDaysAhead(int maxDaysAhead) {
        this.maxDaysAhead = maxDaysAhead;
    }

    public LocalTime getDefaultOpenTime() {
        return defaultOpenTime;
    }

    public void setDefaultOpenTime(LocalTime defaultOpenTime) {
        this.defaultOpenTime = defaultOpenTime;
    }

    public LocalTime getDefaultCloseTime() {
        return defaultCloseTime;
    }

    public void setDefaultCloseTime(LocalTime defaultCloseTime) {
        this.defaultCloseTime = defaultCloseTime;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
