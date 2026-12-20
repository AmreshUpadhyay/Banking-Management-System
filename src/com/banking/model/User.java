package com.banking.model;

import java.time.LocalDateTime;

/**
 * A registered customer (row of the users table).
 * passwordHash holds the PBKDF2 hash, never the real password.
 */
public record User(int userId, String customerId, String username, String passwordHash,
                   String fullName, String email, String phone, String address,
                   LocalDateTime createdAt) {
}
