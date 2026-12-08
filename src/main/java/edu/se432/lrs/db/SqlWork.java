package edu.se432.lrs.db;

import java.sql.Connection;
import java.sql.SQLException;

/** A unit of JDBC work run by {@link Tx} on a connection it owns. */
@FunctionalInterface
public interface SqlWork<T> {
    T run(Connection c) throws SQLException;
}
