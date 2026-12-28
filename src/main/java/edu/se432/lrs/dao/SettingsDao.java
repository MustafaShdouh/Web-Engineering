package edu.se432.lrs.dao;

import edu.se432.lrs.model.SystemSettings;

import java.sql.Connection;
import java.sql.SQLException;

/** SQL on the single row of system_settings (owner S1). */
public interface SettingsDao {

    SystemSettings load(Connection c) throws SQLException;

    void save(Connection c, SystemSettings s, long updatedBy) throws SQLException;
}
