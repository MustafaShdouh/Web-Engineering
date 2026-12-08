package edu.se432.lrs.rules;

import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.Verdict;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class ReservationRules {

    private ReservationRules() {
    }

    public static Verdict check(Resource resource, LocalDateTime start, LocalDateTime end,
                                SystemSettings rules, LocalDateTime now) {
        if (resource == null || rules == null || now == null
                || start == null || end == null || !end.isAfter(start)) {
            return Verdict.INVALID_RANGE;
        }
        if (!isOnGrid(start) || !isOnGrid(end)) {
            return Verdict.OFF_GRID;
        }
        if (resource.getStatus() != ResourceStatus.AVAILABLE) {
            return Verdict.RESOURCE_NOT_AVAILABLE;
        }
        if (start.isBefore(now)) {
            return Verdict.IN_PAST;
        }
        if (start.toLocalDate().isAfter(now.toLocalDate().plusDays(rules.getMaxDaysAhead()))) {
            return Verdict.TOO_FAR_AHEAD;
        }
        if (Duration.between(start, end).toMinutes() > rules.getMaxReservationMinutes()) {
            return Verdict.TOO_LONG;
        }

        LocalTime open = resource.getOpenTime() != null ? resource.getOpenTime() : rules.getDefaultOpenTime();
        LocalTime close = resource.getCloseTime() != null ? resource.getCloseTime() : rules.getDefaultCloseTime();
        if (!start.toLocalDate().equals(end.toLocalDate())
                || (open != null && start.toLocalTime().isBefore(open))
                || (close != null && end.toLocalTime().isAfter(close))) {
            return Verdict.OUTSIDE_HOURS;
        }

        return Verdict.OK;
    }

    private static boolean isOnGrid(LocalDateTime dt) {
        return dt.getMinute() % 15 == 0 && dt.getSecond() == 0 && dt.getNano() == 0;
    }
}