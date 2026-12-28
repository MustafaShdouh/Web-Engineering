package edu.se432.lrs.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.se432.lrs.exception.AppException;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.DataAccessException;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

class SqlErrorsTest {

    @ParameterizedTest(name = "SQLSTATE {0} -> {1}")
    @CsvSource({
        "23P01, OVERLAP",
        "23505, DUPLICATE",
        "23503, IN_USE",
        "23001, IN_USE",
        "40001, RETRY",
        "40P01, RETRY"
    })
    void mapsConflictStates(String state, String code) {
        AppException e = SqlErrors.translate(new SQLException("boom", state));
        ConflictException c = assertInstanceOf(ConflictException.class, e);
        assertEquals(code, c.getCode());
    }

    @Test
    void unknownStateBecomesDataAccessException() {
        SQLException cause = new SQLException("syntax error", "42601");
        AppException e = SqlErrors.translate(cause);
        assertInstanceOf(DataAccessException.class, e);
        assertEquals("DATA_ACCESS", e.getCode());
        assertSame(cause, e.getCause());
    }

    @Test
    void missingStateBecomesDataAccessException() {
        AppException e = SqlErrors.translate(new SQLException("no state"));
        assertInstanceOf(DataAccessException.class, e);
    }

    @Test
    void keepsConstraintNameInMessage() {
        ServerErrorMessage m = new ServerErrorMessage(
                "SERROR\0C23P01\0Mconflicting key value\0nex_reservation_overlap\0\0");
        AppException e = SqlErrors.translate(new PSQLException(m));
        assertEquals("OVERLAP", e.getCode());
        assertTrue(e.getMessage().contains("ex_reservation_overlap"), e.getMessage());
    }

    @Test
    void usesNextExceptionWhenOuterHasNoState() {
        SQLException outer = new SQLException("batch failed");
        outer.setNextException(new SQLException("duplicate", "23505"));
        assertEquals("DUPLICATE", SqlErrors.translate(outer).getCode());
    }
}
