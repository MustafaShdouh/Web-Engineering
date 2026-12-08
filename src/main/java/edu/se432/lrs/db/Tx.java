package edu.se432.lrs.db;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * Runs one unit of work in one database transaction.
 * Services call exactly one {@code inTransaction} or {@code readOnly} per public method;
 * DAOs only ever receive the connection and never open, commit or close it.
 */
public final class Tx {

    private final DataSource ds;

    public Tx(DataSource ds) {
        this.ds = ds;
    }

    /**
     * autoCommit=false, run, commit; on any exception rollback and rethrow.
     * SQLException is translated with SqlErrors.translate. AppExceptions pass through unchanged.
     */
    public <T> T inTransaction(SqlWork<T> work) {
        return run(work, false);
    }

    /** Same but connection.setReadOnly(true); used for every pure read. */
    public <T> T readOnly(SqlWork<T> work) {
        return run(work, true);
    }

    private <T> T run(SqlWork<T> work, boolean readOnly) {
        Connection c;
        try {
            c = ds.getConnection();
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        }
        boolean oldAutoCommit = true;
        boolean oldReadOnly = false;
        try {
            oldAutoCommit = c.getAutoCommit();
            oldReadOnly = c.isReadOnly();
            // Read-only must be set before the transaction starts (PostgreSQL then uses BEGIN READ ONLY).
            if (readOnly != oldReadOnly) {
                c.setReadOnly(readOnly);
            }
            c.setAutoCommit(false);

            T result = work.run(c);
            c.commit();
            return result;
        } catch (SQLException e) {
            rollback(c, e);
            throw SqlErrors.translate(e);
        } catch (RuntimeException | Error e) {
            // AppExceptions and any other unchecked exception pass through unchanged.
            rollback(c, e);
            throw e;
        } finally {
            restoreAndClose(c, oldAutoCommit, oldReadOnly);
        }
    }

    private static void rollback(Connection c, Throwable cause) {
        try {
            c.rollback();
        } catch (SQLException rollbackFailure) {
            cause.addSuppressed(rollbackFailure);
        }
    }

    private static void restoreAndClose(Connection c, boolean autoCommit, boolean readOnly) {
        try {
            try {
                c.setAutoCommit(autoCommit);
                c.setReadOnly(readOnly);
            } finally {
                c.close();
            }
        } catch (SQLException ignored) {
            // The pool discards a broken connection; nothing useful can be done here and the
            // original outcome (result or exception) must not be replaced by a cleanup failure.
        }
    }

}
