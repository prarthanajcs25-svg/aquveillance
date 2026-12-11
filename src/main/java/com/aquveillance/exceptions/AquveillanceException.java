package com.aquveillance.exceptions;

/** Base checked exception for every application-specific error. */
public class AquveillanceException extends Exception {
    public AquveillanceException(String message) { super(message); }
    public AquveillanceException(String message, Throwable cause) { super(message, cause); }
}
