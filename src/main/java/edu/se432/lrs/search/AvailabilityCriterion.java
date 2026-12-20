package edu.se432.lrs.search;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AvailabilityCriterion implements SearchCriterion {
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;

    public AvailabilityCriterion(LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    @Override
    public boolean isActive() {
        return date != null && startTime != null && endTime != null && endTime.isAfter(startTime);
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            LocalDateTime start = date.atTime(startTime);
            LocalDateTime end = date.atTime(endTime);
            where.and(
                    "NOT EXISTS (SELECT 1 FROM reservation r "
                            + "WHERE r.resource_id = v_resource.id "
                            + "AND r.status IN ('PENDING', 'APPROVED') "
                            + "AND r.start_at < ? AND r.end_at > ?)",
                    end, start
            );
            where.and(
                    "NOT EXISTS (SELECT 1 FROM maintenance_window m "
                            + "WHERE m.resource_id = v_resource.id "
                            + "AND m.status = 'SCHEDULED' "
                            + "AND m.start_at < ? AND m.end_at > ?)",
                    end, start
            );
        }
    }
}