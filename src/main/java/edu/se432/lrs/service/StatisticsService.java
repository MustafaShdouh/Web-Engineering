package edu.se432.lrs.service;

import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.UtilizationRow;

import java.time.LocalDate;
import java.util.List;

/** Statistics page (owner S2), scoped by the actor's managed department. */
public interface StatisticsService {

    List<UtilizationRow> utilization(SessionUser actor, LocalDate from, LocalDate toInclusive);

    ReservationStats reservationStats(SessionUser actor, LocalDate from, LocalDate toInclusive);
}
