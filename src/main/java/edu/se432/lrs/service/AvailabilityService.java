package edu.se432.lrs.service;

import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.TimeSlot;

import java.time.LocalDateTime;
import java.util.List;

/** Availability checks and weekly calendar slot aggregation (owner S3). */
public interface AvailabilityService {

    AvailabilityResult check(SessionUser user, long resourceId, LocalDateTime start, LocalDateTime end);

    List<TimeSlot> slots(SessionUser user, long resourceId, LocalDateTime from, LocalDateTime to);
}