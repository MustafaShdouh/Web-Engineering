package edu.se432.lrs.exception;

/** The user may see the item but not perform this action on it. Code "FORBIDDEN" (shown as 403). */
public class ForbiddenException extends AppException {

    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
}
