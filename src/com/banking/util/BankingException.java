package com.banking.util;

/**
 * Checked exception for business-rule problems such as a wrong password,
 * insufficient balance or invalid input. Its message is safe to show the user.
 */
public class BankingException extends Exception {

    public BankingException(String message) {
        super(message);
    }
}
