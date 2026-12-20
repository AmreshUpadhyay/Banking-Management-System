package com.banking.util;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Generates customer IDs, account numbers and transaction references.
 * The service layer checks each generated value against the database
 * and retries if it is already in use.
 */
public final class IdGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private IdGenerator() {
    }

    /** Customer ID such as CUS04817233. */
    public static String customerId() {
        return "CUS" + String.format("%08d", RANDOM.nextInt(100_000_000));
    }

    /** 12-digit account number that starts with 1, such as 148830215597. */
    public static String accountNumber() {
        StringBuilder sb = new StringBuilder("1");
        for (int i = 0; i < 11; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    /** Transaction reference such as TXN20261219103045482913. */
    public static String transactionRef() {
        return "TXN" + LocalDateTime.now().format(STAMP) + String.format("%06d", RANDOM.nextInt(1_000_000));
    }
}
