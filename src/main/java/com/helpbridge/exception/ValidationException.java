package com.helpbridge.exception;

/**
 * Thrown when a user action breaks a business rule (missing field, wrong status, no permission).
 * The message is written for the end user and is shown directly in a dialog.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
