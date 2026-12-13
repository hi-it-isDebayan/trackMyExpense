package com.trackmyexpense.exception;

/**
 * Thrown when the request is syntactically valid but logically wrong,
 * for example a Food category on an income transaction.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
