package edu.se432.lrs.exception;

/**
 * The action clashes with the current state of the data. The code is one of the
 * conflict codes listed in Shared Contract A.5 (OVERLAP, DUPLICATE, IN_USE, RETRY, ...).
 */
public class ConflictException extends AppException {

    public ConflictException(String code, String message) {
        super(code, message);
    }
}
