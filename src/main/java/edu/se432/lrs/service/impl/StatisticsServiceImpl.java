package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.StatisticsDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ReservationStats;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.model.UtilizationRow;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.service.StatisticsService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Statistics for the actor's scope: everything for SYS_ADMIN, the managed department for LAB_ADMIN. */
public class StatisticsServiceImpl implements StatisticsService {

    private final Tx tx;
    private final StatisticsDao stats;
    private final SettingsService settings;

    public StatisticsServiceImpl(Tx tx, StatisticsDao stats, SettingsService settings) {
        this.tx = tx;
        this.stats = stats;
        this.settings = settings;
    }

    @Override
    public List<UtilizationRow> utilization(SessionUser actor, LocalDate from, LocalDate toInclusive) {
        Integer scope = scopeOf(actor);
        checkPeriod(from, toInclusive);
        SystemSettings s = settings.get();
        return tx.readOnly(c -> stats.utilization(c, scope, from, toInclusive,
                s.getDefaultOpenTime(), s.getDefaultCloseTime()));
    }

    @Override
    public ReservationStats reservationStats(SessionUser actor, LocalDate from, LocalDate toInclusive) {
        Integer scope = scopeOf(actor);
        checkPeriod(from, toInclusive);
        return tx.readOnly(c -> stats.reservationStats(c, scope, from, toInclusive));
    }

    private static Integer scopeOf(SessionUser actor) {
        if (actor == null || !actor.hasRole(Role.LAB_ADMIN, Role.SYS_ADMIN)) {
            throw new ForbiddenException("Only administrators can see statistics.");
        }
        return AccessPolicy.managedScope(actor);
    }

    /** from <= to, at most 366 days (A.11). */
    static void checkPeriod(LocalDate from, LocalDate to) {
        if (from == null) {
            throw new ValidationException("from", "Choose a start date.");
        }
        if (to == null) {
            throw new ValidationException("to", "Choose an end date.");
        }
        if (from.getYear() < 1 || from.getYear() > 9999) {
            throw new ValidationException("from", "Enter a valid date.");
        }
        if (to.getYear() < 1 || to.getYear() > 9999) {
            throw new ValidationException("to", "Enter a valid date.");
        }
        if (from.isAfter(to)) {
            throw new ValidationException("to", "The end date must be on or after the start date.");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > 366) {
            throw new ValidationException("to", "The period can be at most 366 days.");
        }
    }
}
