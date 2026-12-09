package edu.se432.lrs.service;

import edu.se432.lrs.model.AvailabilityResult;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.TimeSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Availability checking and timeline slots (owner S3, A.7). */
public interface AvailabilityService {

    AvailabilityResult check(SessionUser user, long resourceId, LocalDateTime start, LocalDateTime end);

    List<TimeSlot> slots(SessionUser user, long resourceId, LocalDate from, int days);
}