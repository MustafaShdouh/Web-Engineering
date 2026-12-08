package edu.se432.lrs.exception;

/** An unexpected database failure. Code "DATA_ACCESS". Never shown to the user in detail (500 page). */
public class DataAccessException extends AppException {

    public DataAccessException(String message, Throwable cause) {
        super("DATA_ACCESS", message, cause);
    }
}
