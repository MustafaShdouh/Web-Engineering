package edu.se432.lrs.service;

import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.support.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettingsIT {

    private SettingsService settings;
    private SessionUser admin;

    @BeforeEach
    void reset() {
        TestDb.reset();
        settings = new SettingsServiceImpl(TestDb.tx(), new JdbcSettingsDao());
        admin = TestDb.session(TestDb.user(Role.SYS_ADMIN, 1));
    }

    @Test
    void updateIsVisibleAtOnceAndStored() {
        SystemSettings before = settings.get();
        assertEquals(240, before.getMaxReservationMinutes());

        settings.update(admin, values(60, 14, "09:00", "17:30"));

        for (SettingsService s : new SettingsService[]{settings,
                new SettingsServiceImpl(TestDb.tx(), new JdbcSettingsDao())}) {
            assertEquals(60, s.get().getMaxReservationMinutes());
            assertEquals(14, s.get().getMaxDaysAhead());
            assertEquals(LocalTime.of(9, 0), s.get().getDefaultOpenTime());
            assertEquals(LocalTime.of(17, 30), s.get().getDefaultCloseTime());
        }
        assertFalse(settings.get().getUpdatedAt().isBefore(before.getUpdatedAt()));
    }

    @Test
    void invalidValuesAreFieldErrorsAndChangeNothing() {
        assertField("defaultCloseTime", values(60, 14, "09:00", "09:00"));
        assertField("defaultCloseTime", values(60, 14, "18:00", "09:00"));
        assertField("defaultOpenTime", values(60, 14, "09:10", "17:00"));
        assertField("maxReservationMinutes", values(10, 14, "09:00", "17:00"));
        assertField("maxReservationMinutes", values(50, 14, "09:00", "17:00"));
        assertField("maxDaysAhead", values(60, 366, "09:00", "17:00"));
        assertEquals(240, settings.get().getMaxReservationMinutes());
    }

    @Test
    void onlyASystemAdministratorChangesThem() {
        SessionUser labAdmin = TestDb.session(TestDb.labAdmin(1));
        assertThrows(ForbiddenException.class, () -> settings.update(labAdmin, values(60, 14, "09:00", "17:00")));
    }

    private void assertField(String field, SystemSettings s) {
        ValidationException e = assertThrows(ValidationException.class, () -> settings.update(admin, s));
        assertEquals(Set.of(field), e.getFieldErrors().keySet());
    }

    private static SystemSettings values(int minutes, int days, String open, String close) {
        SystemSettings s = new SystemSettings();
        s.setMaxReservationMinutes(minutes);
        s.setMaxDaysAhead(days);
        s.setDefaultOpenTime(LocalTime.parse(open));
        s.setDefaultCloseTime(LocalTime.parse(close));
        return s;
    }
}
