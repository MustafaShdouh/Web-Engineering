package edu.se432.lrs.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One or more form fields are invalid. Code "VALIDATION". Keys are the HTML field names of A.11. */
public class ValidationException extends AppException {

    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("VALIDATION", firstMessage(fieldErrors));
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public ValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    private static String firstMessage(Map<String, String> errors) {
        if (errors == null || errors.isEmpty()) {
            return "Please correct the highlighted fields.";
        }
        return errors.values().iterator().next();
    }
}
