package com.banking.util;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Runs a block of database work as one atomic unit. Either every statement
 * succeeds and is committed, or everything is rolled back. Used for all money
 * movements so a failed transfer can never leave money created or destroyed.
 */
public final class DBTransaction {

    /** A unit of work that receives an open connection with auto-commit turned off. */
    @FunctionalInterface
    public interface Work<T> {
        T execute(Connection conn) throws BankingException;
    }

    private DBTransaction() {
    }

    public static <T> T execute(Work<T> work) throws BankingException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (BankingException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error during transaction", e);
        }
    }
}
