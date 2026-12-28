package edu.se432.lrs.db;

import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.DataAccessException;

import java.sql.SQLException;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

/** Translates PostgreSQL errors (by SQLSTATE) into the exceptions of Shared Contract A.5. */
public final class SqlErrors {

    private SqlErrors() {
    }

    /**
     * 23P01 -> ConflictException("OVERLAP"); 23505 -> ConflictException("DUPLICATE");
     * 23503/23001 -> ConflictException("IN_USE"); 40001/40P01 -> ConflictException("RETRY");
     * anything else -> DataAccessException. Keeps the constraint name in the message.
     */
    public static AppException translate(SQLException e) {
        SQLException source = firstWithState(e);
        String state = source == null ? null : source.getSQLState();
        String constraint = source == null ? null : constraintName(source);
        String suffix = constraint == null ? "" : " [" + constraint + "]";

        if (state != null) {
            switch (state) {
                case "23P01":
                    return new ConflictException("OVERLAP", "Already reserved at that time" + suffix);
                case "23505":
                    return new ConflictException("DUPLICATE", "This value already exists" + suffix);
                case "23503":
                case "23001":               // ON DELETE RESTRICT, since PostgreSQL 18
                    return new ConflictException("IN_USE", "This item is still in use" + suffix);
                case "40001":
                case "40P01":
                    return new ConflictException("RETRY", "The database was busy. Please try again" + suffix);
                default:
                    break;
            }
        }
        return new DataAccessException("Database error (SQLSTATE " + state + ")" + suffix, e);
    }

    /** The first exception of the chain (itself, then getNextException, then causes) that has a SQLSTATE. */
    private static SQLException firstWithState(SQLException e) {
        for (SQLException cur = e; cur != null; cur = cur.getNextException()) {
            if (cur.getSQLState() != null) {
                return cur;
            }
        }
        for (Throwable cur = e.getCause(); cur != null; cur = cur.getCause()) {
            if (cur instanceof SQLException s && s.getSQLState() != null) {
                return s;
            }
        }
        return e;
    }

    private static String constraintName(SQLException e) {
        if (e instanceof PSQLException p) {
            ServerErrorMessage m = p.getServerErrorMessage();
            if (m != null) {
                return m.getConstraint();
            }
        }
        return null;
    }
}
