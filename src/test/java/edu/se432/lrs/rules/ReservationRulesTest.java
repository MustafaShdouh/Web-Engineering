package edu.se432.lrs.rules;

import edu.se432.lrs.model.Laboratory;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.Verdict;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReservationRulesTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);

    private static SystemSettings defaultSettings() {
        SystemSettings s = new SystemSettings();
        s.setDefaultOpenTime(LocalTime.of(8, 0));
        s.setDefaultCloseTime(LocalTime.of(20, 0));
        s.setMaxDaysAhead(14);
        s.setMaxReservationMinutes(240);
        return s;
    }

    private static Resource availableResource() {
        Resource r = new Laboratory();
        r.setStatus(ResourceStatus.AVAILABLE);
        return r;
    }

    @Test
    void openAndCloseTimePreferResourceOverridesOverSystemDefaults() {
        SystemSettings settings = defaultSettings();
        Resource resource = availableResource();

        assertEquals(LocalTime.of(8, 0), ReservationRules.openTime(resource, settings));
        assertEquals(LocalTime.of(20, 0), ReservationRules.closeTime(resource, settings));

        resource.setOpenTime(LocalTime.of(9, 0));
        resource.setCloseTime(LocalTime.of(17, 30));

        assertEquals(LocalTime.of(9, 0), ReservationRules.openTime(resource, settings));
        assertEquals(LocalTime.of(17, 30), ReservationRules.closeTime(resource, settings));
        assertNull(ReservationRules.openTime(null, null));
        assertNull(ReservationRules.closeTime(null, null));
    }

    @Test
    void validRequestReturnsOk() {
        LocalDateTime start = NOW.plusHours(1);
        LocalDateTime end = start.plusHours(2);

        assertEquals(Verdict.OK, ReservationRules.check(availableResource(), start, end, defaultSettings(), NOW));
    }

    @Test
    void differentDatesReturnInvalidRangeBeforeOutsideHours() {
        LocalDateTime start = NOW.plusDays(1).withHour(19).withMinute(0);
        LocalDateTime end = NOW.plusDays(2).withHour(10).withMinute(0);

        assertEquals(Verdict.INVALID_RANGE, ReservationRules.check(availableResource(), start, end, defaultSettings(), NOW));
    }

    @Test
    void startEqualToNowReturnsInPast() {
        LocalDateTime start = NOW;
        LocalDateTime end = NOW.plusHours(1);

        assertEquals(Verdict.IN_PAST, ReservationRules.check(availableResource(), start, end, defaultSettings(), NOW));
    }

    @Test
    void checkOrderMatchesContractPrecedence() {
        SystemSettings settings = defaultSettings();
        Resource unavailable = availableResource();
        unavailable.setStatus(ResourceStatus.UNDER_MAINTENANCE);

        // Violates everything at once -> INVALID_RANGE wins first
        LocalDateTime badRangeStart = NOW.minusHours(1).withMinute(7);
        LocalDateTime badRangeEnd = badRangeStart.minusMinutes(15);
        assertEquals(Verdict.INVALID_RANGE, ReservationRules.check(unavailable, badRangeStart, badRangeEnd, settings, NOW));

        // Valid range, but off 15-minute grid + in past + unavailable + outside hours -> OFF_GRID wins 2nd
        LocalDateTime offGridStart = NOW.minusHours(3).withMinute(5);
        LocalDateTime offGridEnd = offGridStart.plusHours(6);
        assertEquals(Verdict.OFF_GRID, ReservationRules.check(unavailable, offGridStart, offGridEnd, settings, NOW));

        // On grid, in past + too long + unavailable + outside hours -> IN_PAST wins 3rd
        LocalDateTime pastStart = NOW.minusHours(4);
        LocalDateTime pastEnd = pastStart.plusHours(5);
        assertEquals(Verdict.IN_PAST, ReservationRules.check(unavailable, pastStart, pastEnd, settings, NOW));

        // Future, too far ahead + too long + unavailable + outside hours -> TOO_FAR_AHEAD wins 4th
        LocalDateTime farStart = NOW.plusDays(20).withHour(6).withMinute(0);
        LocalDateTime farEnd = farStart.plusHours(6);
        assertEquals(Verdict.TOO_FAR_AHEAD, ReservationRules.check(unavailable, farStart, farEnd, settings, NOW));

        // Within horizon, too long + unavailable + outside hours -> TOO_LONG wins 5th
        LocalDateTime longStart = NOW.plusDays(1).withHour(6).withMinute(0);
        LocalDateTime longEnd = longStart.plusHours(6);
        assertEquals(Verdict.TOO_LONG, ReservationRules.check(unavailable, longStart, longEnd, settings, NOW));

        // Within max duration, unavailable + outside hours -> RESOURCE_NOT_AVAILABLE wins 6th
        LocalDateTime unavailStart = NOW.plusDays(1).withHour(6).withMinute(0);
        LocalDateTime unavailEnd = unavailStart.plusHours(1);
        assertEquals(Verdict.RESOURCE_NOT_AVAILABLE, ReservationRules.check(unavailable, unavailStart, unavailEnd, settings, NOW));

        // Available resource, outside operating hours -> OUTSIDE_HOURS wins 7th
        assertEquals(Verdict.OUTSIDE_HOURS, ReservationRules.check(availableResource(), unavailStart, unavailEnd, settings, NOW));
    }
}