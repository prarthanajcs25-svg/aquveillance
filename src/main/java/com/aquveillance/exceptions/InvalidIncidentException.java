package com.aquveillance.exceptions;

/** Thrown when an incident report is incomplete or too long. */
public class InvalidIncidentException extends AquveillanceException {
    public InvalidIncidentException(String message) { super(message); }
}
