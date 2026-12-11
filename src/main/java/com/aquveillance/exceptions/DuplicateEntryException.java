package com.aquveillance.exceptions;

/** Thrown when a unique value (e.g. lake name, station name) already exists. */
public class DuplicateEntryException extends DataAccessException {
    public DuplicateEntryException(String message, Throwable cause) { super(message, cause); }
}
