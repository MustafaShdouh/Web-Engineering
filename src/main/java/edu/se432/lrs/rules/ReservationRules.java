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

    public static LocalTime openTime(Resource r, SystemSettings s) {
        if (r != null && r.getOpenTime() != null) {
            return r.getOpenTime();
        }
        return s != null ? s.getDefaultOpenTime() : null;
    }

    public static LocalTime closeTime(Resource r, SystemSettings s) {
        if (r != null && r.getCloseTime() != null) {
            return r.getCloseTime();
        }
        return s != null ? s.getDefaultCloseTime() : null;
    }

    public static Verdict check(Resource resource, LocalDateTime start, LocalDateTime end,
                                SystemSettings rules, LocalDateTime now) {
        if (resource == null || rules == null || now == null
                || start == null || end == null
                || !end.isAfter(start)
                || !start.toLocalDate().equals(end.toLocalDate())) {
            return Verdict.INVALID_RANGE;
        }
        if (!isOnGrid(start) || !isOnGrid(end)) {
            return Verdict.OFF_GRID;
        }
        if (!start.isAfter(now)) {
            return Verdict.IN_PAST;
        }
        if (start.toLocalDate().isAfter(now.toLocalDate().plusDays(rules.getMaxDaysAhead()))) {
            return Verdict.TOO_FAR_AHEAD;
        }
        if (Duration.between(start, end).toMinutes() > rules.getMaxReservationMinutes()) {
            return Verdict.TOO_LONG;
        }
        if (resource.getStatus() != ResourceStatus.AVAILABLE) {
            return Verdict.RESOURCE_NOT_AVAILABLE;
        }

        LocalTime open = openTime(resource, rules);
        LocalTime close = closeTime(resource, rules);
        if ((open != null && start.toLocalTime().isBefore(open))
                || (close != null && end.toLocalTime().isAfter(close))) {
            return Verdict.OUTSIDE_HOURS;
        }

        return Verdict.OK;
    }

    private static boolean isOnGrid(LocalDateTime dt) {
        return dt.getMinute() % 15 == 0 && dt.getSecond() == 0 && dt.getNano() == 0;
    }
}