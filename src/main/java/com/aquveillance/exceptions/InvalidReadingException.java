package com.aquveillance.exceptions;

/** Thrown when a water-quality reading is out of range, malformed or incomplete. */
public class InvalidReadingException extends AquveillanceException {
    public InvalidReadingException(String message) { super(message); }
    public InvalidReadingException(String message, Throwable cause) { super(message, cause); }
}
