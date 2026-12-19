package com.example.healthapi.exception;

/** A requested resource does not exist; mapped to 404 with an OperationOutcome. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
