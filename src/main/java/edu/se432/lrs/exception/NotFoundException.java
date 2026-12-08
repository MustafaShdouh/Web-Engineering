package edu.se432.lrs.exception;

/** The item does not exist or the user may not know it exists. Code "NOT_FOUND" (shown as 404). */
public class NotFoundException extends AppException {

    public NotFoundException(String what) {
        super("NOT_FOUND", what + " not found");
    }
}
