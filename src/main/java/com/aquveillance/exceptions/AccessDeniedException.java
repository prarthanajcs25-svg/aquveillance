package com.aquveillance.exceptions;

/** Thrown when the signed-in user's role does not allow an action. */
public class AccessDeniedException extends AquveillanceException {
    public AccessDeniedException(String message) { super(message); }
}
