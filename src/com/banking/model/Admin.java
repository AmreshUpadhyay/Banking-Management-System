package com.banking.model;

/** A bank administrator (row of the admin table). */
public record Admin(int adminId, String username, String passwordHash, String fullName) {
}
