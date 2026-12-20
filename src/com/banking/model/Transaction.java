package com.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One money movement (row of the transactions table).
 * accountNumber and counterpartyNumber are filled in when reading history
 * (they come from a JOIN). They are null for a transaction that was just created.
 */
public record Transaction(String transactionRef, int accountId, Integer relatedAccountId,
                          String accountNumber, String counterpartyNumber, TransactionType type,
                          BigDecimal amount, BigDecimal balanceAfter, String description,
                          LocalDateTime transactionDate) {

    /** Builds a new transaction ready to be inserted into the database. */
    public static Transaction newEntry(String ref, int accountId, Integer relatedAccountId,
                                       TransactionType type, BigDecimal amount, BigDecimal balanceAfter,
                                       String description, LocalDateTime when) {
        return new Transaction(ref, accountId, relatedAccountId, null, null,
                type, amount, balanceAfter, description, when);
    }
}
