package sams.exception;

/**
 * Custom checked exception for Student Academic Management System errors
 * such as duplicate IDs, missing records, or invalid business values.
 */
public class SamsException extends Exception {

    public SamsException(String message) {
        super(message);
    }
}

