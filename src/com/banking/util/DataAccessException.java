package com.banking.util;

/**
 * Unchecked exception that wraps a database (SQLException) error, so the DAO
 * and service layers do not have to declare SQLException everywhere.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
        // Print the underlying SQL error to the console for debugging.
        System.err.println(message + ": " + cause.getMessage());
    }
}
