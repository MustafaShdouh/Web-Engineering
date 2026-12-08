package edu.se432.lrs.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.DataAccessException;
import edu.se432.lrs.support.TestDb;

import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TxIT {

    private final Tx tx = TestDb.tx();

    @BeforeAll
    static void resetDatabase() {
        TestDb.reset();
    }

    @Test
    void commitsOnSuccess() {
        tx.inTransaction(c -> insertFaculty(c, "Tx commit"));
        assertEquals(1, countFaculty("Tx commit"));
    }

    @Test
    void rollsBackOnSqlException() {
        AppException e = assertThrows(AppException.class, () -> tx.inTransaction(c -> {
            insertFaculty(c, "Tx sql rollback");
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM no_such_table")) {
                ps.executeQuery();
            }
            return null;
        }));
        assertInstanceOf(DataAccessException.class, e);
        assertEquals(0, countFaculty("Tx sql rollback"));
    }

    @Test
    void translatesConstraintViolationAndRollsBack() {
        AppException e = assertThrows(AppException.class, () -> tx.inTransaction(c -> {
            insertFaculty(c, "Tx dup other");
            insertFaculty(c, "Engineering");          // already in seed.sql: 23505
            return null;
        }));
        assertEquals("DUPLICATE", e.getCode());
        assertEquals(0, countFaculty("Tx dup other"));
    }

    @Test
    void rollsBackOnAppExceptionAndPassesItThroughUnchanged() {
        ConflictException thrown = new ConflictException("INVALID_STATE", "nope");
        ConflictException caught = assertThrows(ConflictException.class, () -> tx.inTransaction(c -> {
            insertFaculty(c, "Tx app rollback");
            throw thrown;
        }));
        assertSame(thrown, caught);
        assertEquals(0, countFaculty("Tx app rollback"));
    }

    @Test
    void readOnlyAllowsReads() {
        long n = tx.readOnly(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM faculty");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
        assertTrue(n >= 3);
    }

    @Test
    void readOnlyRejectsWrites() {
        AppException e = assertThrows(AppException.class,
                () -> tx.readOnly(c -> insertFaculty(c, "Tx read only")));
        assertInstanceOf(DataAccessException.class, e);
        assertEquals(0, countFaculty("Tx read only"));
    }

    @Test
    void restoresConnectionStateBeforeReturningItToThePool() {
        RecordingDataSource rec = new RecordingDataSource(TestDb.dataSource());
        Tx recordingTx = new Tx(rec);

        recordingTx.inTransaction(c -> {
            assertFalse(c.getAutoCommit());
            return insertFaculty(c, "Tx restore 1");
        });
        recordingTx.readOnly(c -> {
            assertTrue(c.isReadOnly());
            return null;
        });
        assertThrows(ConflictException.class, () -> recordingTx.inTransaction(c -> {
            throw new ConflictException("STALE", "x");
        }));
        assertThrows(DataAccessException.class,
                () -> recordingTx.readOnly(c -> insertFaculty(c, "Tx restore 2")));

        assertEquals(4, rec.closed.size(), "every connection was closed (returned to the pool)");
        for (boolean[] state : rec.closed) {
            assertTrue(state[0], "autoCommit restored to true");
            assertFalse(state[1], "readOnly restored to false");
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Long insertFaculty(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO faculty (name) VALUES (?) RETURNING id")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static int countFaculty(String name) {
        try (Connection c = TestDb.dataSource().getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM faculty WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Wraps a DataSource and records {autoCommit, readOnly} of each connection at the moment it is closed. */
    private static final class RecordingDataSource implements DataSource {
        private final DataSource delegate;
        final List<boolean[]> closed = new ArrayList<>();

        RecordingDataSource(DataSource delegate) {
            this.delegate = delegate;
        }

        @Override
        public Connection getConnection() throws SQLException {
            Connection real = delegate.getConnection();
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        if (method.getName().equals("close")) {
                            closed.add(new boolean[] {real.getAutoCommit(), real.isReadOnly()});
                        }
                        try {
                            return method.invoke(real, args);
                        } catch (InvocationTargetException ex) {
                            throw ex.getCause();
                        }
                    });
        }

        @Override
        public Connection getConnection(String user, String password) throws SQLException {
            throw new SQLFeatureNotSupportedException();
        }

        @Override public PrintWriter getLogWriter() { return null; }
        @Override public void setLogWriter(PrintWriter out) { }
        @Override public void setLoginTimeout(int seconds) { }
        @Override public int getLoginTimeout() { return 0; }
        @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }
        @Override public <T> T unwrap(Class<T> iface) throws SQLException { throw new SQLException("not a wrapper"); }
        @Override public boolean isWrapperFor(Class<?> iface) { return false; }
    }
}
