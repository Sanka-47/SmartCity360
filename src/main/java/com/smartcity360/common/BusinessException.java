package com.smartcity360.common;

/**
 * Thrown when a business rule or invariant validation fails.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
