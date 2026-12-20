package com.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A bank account (row of the accounts table). */
public record Account(int accountId, String accountNumber, int userId, AccountType accountType,
                      BigDecimal balance, Status status, LocalDateTime createdAt) {

    /** Shown in the account drop-down lists, e.g. "SAVINGS | 100000000001". */
    @Override
    public String toString() {
        return accountType + " | " + accountNumber;
    }
}
