package com.banking.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Input validation rules shared by the screens and services.
 * Each method throws a BankingException with a user-friendly message.
 */
public final class ValidationUtil {

    /** Largest amount allowed in a single deposit, withdrawal or transfer. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

    private static final int MAX_PASSWORD_LENGTH = 64;
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,99}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,15}$");
    private static final Pattern ACCOUNT_NUMBER_PATTERN = Pattern.compile("^[0-9]{12}$");

    private ValidationUtil() {
    }

    public static void requireText(String value, String fieldName) throws BankingException {
        if (value == null || value.trim().isEmpty()) {
            throw new BankingException(fieldName + " is required.");
        }
    }

    public static void validateFullName(String name) throws BankingException {
        requireText(name, "Full name");
        if (!NAME_PATTERN.matcher(name.trim()).matches()) {
            throw new BankingException("Full name may contain only letters, spaces, dots, hyphens and apostrophes.");
        }
    }

    public static void validateUsername(String username) throws BankingException {
        requireText(username, "Username");
        if (!USERNAME_PATTERN.matcher(username.trim()).matches()) {
            throw new BankingException("Username must be 4-20 characters: letters, digits or underscore.");
        }
    }

    public static void validateEmail(String email) throws BankingException {
        requireText(email, "Email");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new BankingException("Please enter a valid email address.");
        }
    }

    public static void validatePhone(String phone) throws BankingException {
        requireText(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
            throw new BankingException("Phone number must have 10-15 digits (an optional leading + is allowed).");
        }
    }

    public static void validateAddress(String address) throws BankingException {
        if (address != null && address.trim().length() > 255) {
            throw new BankingException("Address is too long (maximum 255 characters).");
        }
    }

    /** Password rules: 8-64 characters with upper case, lower case, a digit and a special character. */
    public static void validatePassword(String password) throws BankingException {
        if (password == null || password.length() < 8 || password.length() > MAX_PASSWORD_LENGTH) {
            throw new BankingException("Password must be between 8 and 64 characters long.");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new BankingException("Password must contain at least one uppercase letter.");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new BankingException("Password must contain at least one lowercase letter.");
        }
        if (!password.matches(".*\\d.*")) {
            throw new BankingException("Password must contain at least one digit.");
        }
        if (!password.matches(".*[^A-Za-z0-9].*")) {
            throw new BankingException("Password must contain at least one special character (e.g. @, #, !).");
        }
    }

    public static void validateAccountNumber(String accountNumber) throws BankingException {
        requireText(accountNumber, "Destination account number");
        if (!ACCOUNT_NUMBER_PATTERN.matcher(accountNumber.trim()).matches()) {
            throw new BankingException("Account number must be exactly 12 digits.");
        }
    }

    /** Checks that an amount is positive, has at most 2 decimals and is within the limit. */
    public static void checkAmount(BigDecimal amount) throws BankingException {
        if (amount == null) {
            throw new BankingException("Amount is required.");
        }
        if (amount.signum() <= 0) {
            throw new BankingException("Amount must be greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BankingException("Amount can have at most 2 decimal places.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new BankingException("Amount cannot exceed " + MAX_AMOUNT.toPlainString() + " per transaction.");
        }
    }

    /** Converts text typed by the user into a validated BigDecimal with 2 decimal places. */
    public static BigDecimal parseAmount(String text) throws BankingException {
        requireText(text, "Amount");
        BigDecimal amount;
        try {
            amount = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new BankingException("Amount must be a valid number, for example 250.00");
        }
        checkAmount(amount);
        return amount.setScale(2);
    }

    /** Parses an optional yyyy-mm-dd date. Returns null when the text is blank. */
    public static LocalDate parseOptionalDate(String text, String fieldName) throws BankingException {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new BankingException(fieldName + " must be in the format yyyy-mm-dd.");
        }
    }
}
