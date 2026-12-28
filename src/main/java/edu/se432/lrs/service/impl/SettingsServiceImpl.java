package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.SettingsDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.service.SettingsService;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsServiceImpl implements SettingsService {

    private final Tx tx;
    private final SettingsDao settings;

    /** volatile: a change made by one request thread is seen at once by all the others. */
    private volatile SystemSettings cached;

    public SettingsServiceImpl(Tx tx, SettingsDao settings) {
        this.tx = tx;
        this.settings = settings;
    }

    @Override
    public SystemSettings get() {
        SystemSettings s = cached;
        return s != null ? s : loadIfMissing();
    }

    /** synchronized with update, so an old row can never replace a newer one in the cache. */
    private synchronized SystemSettings loadIfMissing() {
        if (cached == null) {
            cached = tx.readOnly(settings::load);
        }
        return cached;
    }

    @Override
    public synchronized void update(SessionUser actor, SystemSettings s) {
        if (!actor.hasRole(Role.SYS_ADMIN)) {
            throw new ForbiddenException("Only a system administrator can change the settings.");
        }
        validate(s);
        cached = tx.inTransaction(c -> {
            settings.save(c, s, actor.getId());
            return settings.load(c);
        });
    }

    private static void validate(SystemSettings s) {
        Map<String, String> errors = new LinkedHashMap<>();
        int minutes = s.getMaxReservationMinutes();
        if (minutes < 15 || minutes > 1440 || minutes % 15 != 0) {
            errors.put("maxReservationMinutes", "Must be a multiple of 15 between 15 and 1440.");
        }
        if (s.getMaxDaysAhead() < 1 || s.getMaxDaysAhead() > 365) {
            errors.put("maxDaysAhead", "Must be between 1 and 365.");
        }
        LocalTime open = s.getDefaultOpenTime();
        LocalTime close = s.getDefaultCloseTime();
        if (!onGrid(open)) {
            errors.put("defaultOpenTime", "Enter a time on a 15-minute boundary.");
        }
        if (!onGrid(close)) {
            errors.put("defaultCloseTime", "Enter a time on a 15-minute boundary.");
        }
        if (onGrid(open) && onGrid(close) && !open.isBefore(close)) {
            errors.put("defaultCloseTime", "Closing time must be after opening time.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private static boolean onGrid(LocalTime t) {
        return t != null && t.getMinute() % 15 == 0 && t.getSecond() == 0 && t.getNano() == 0;
    }
}
