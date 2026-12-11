package com.aquveillance.exceptions;

/** Wraps a java.sql.SQLException so the rest of the app never depends on JDBC classes. */
public class DataAccessException extends AquveillanceException {
    public DataAccessException(String message) { super(message); }
    public DataAccessException(String message, Throwable cause) { super(message, cause); }
}
