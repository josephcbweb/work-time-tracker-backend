package com.worktime.tracker.exception;

/**
 * Exception thrown when trying to register a username that already exists in the system.
 */
public class DuplicateUsernameException extends RuntimeException {
    public DuplicateUsernameException(String message) {
        super(message);
    }
}
