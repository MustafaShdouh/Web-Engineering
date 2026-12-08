package edu.se432.lrs.exception;

/**
 * Base class of every expected failure in LabRes. Unchecked, carries a stable
 * machine-readable code (see Shared Contract A.5) and a short user-facing message.
 */
public class AppException extends RuntimeException {

    private final String code;

    public AppException(String code, String message) {
        super(message);
        this.code = code;
    }

    protected AppException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
