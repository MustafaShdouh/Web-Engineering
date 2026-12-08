package edu.se432.lrs.model;

import java.time.LocalDate;

/** Filters of the reservation lists. Every field is optional (null = no filter). */
public class ReservationFilter {

    private ReservationStatus status;
    private Long resourceId;
    private LocalDate from;
    private LocalDate to;
    private String q;                 // matches resource name or user name/email
    private boolean upcomingOnly;
    private boolean pastOnly;
    private int page = 1;

    public ReservationFilter() {
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public boolean isUpcomingOnly() {
        return upcomingOnly;
    }

    public void setUpcomingOnly(boolean upcomingOnly) {
        this.upcomingOnly = upcomingOnly;
    }

    public boolean isPastOnly() {
        return pastOnly;
    }

    public void setPastOnly(boolean pastOnly) {
        this.pastOnly = pastOnly;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }
}

