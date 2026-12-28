package edu.se432.lrs.service;

import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.model.SystemSettings;

public interface SettingsService {

    /** Cached in memory; reloaded after update. */
    SystemSettings get();

    /** ValidationException. The change is visible to the very next get(). */
    void update(SessionUser actor, SystemSettings s);
}
