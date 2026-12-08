package edu.se432.lrs.exception;

/** Login failed. Codes: "BAD_CREDENTIALS", "ACCOUNT_BLOCKED". */
public class AuthenticationException extends AppException {

    public AuthenticationException(String code, String message) {
        super(code, message);
    }
}
