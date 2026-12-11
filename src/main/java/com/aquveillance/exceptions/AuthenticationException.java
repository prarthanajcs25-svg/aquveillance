package com.aquveillance.exceptions;

/** Thrown for wrong credentials, locked or disabled accounts, and invalid sign-up details. */
public class AuthenticationException extends AquveillanceException {
    public AuthenticationException(String message) { super(message); }
}
