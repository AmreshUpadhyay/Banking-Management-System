package com.banking.util;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting helpers for money and dates shown on screen and in receipts. */
public final class FormatUtil {

    /** Currency symbol (Indian Rupee). Change this constant to use another currency. */
    public static final String CURRENCY = "\u20B9";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private FormatUtil() {
    }

    /** Formats an amount such as 1234.5 as "₹ 1,234.50". */
    public static String money(BigDecimal amount) {
        return amount == null ? "-" : String.format(Locale.US, "%s %,.2f", CURRENCY, amount);
    }

    public static String date(LocalDateTime dateTime) {
        return dateTime.format(DATE);
    }

    public static String time(LocalDateTime dateTime) {
        return dateTime.format(TIME);
    }

    public static String dateTime(LocalDateTime dateTime) {
        return date(dateTime) + " " + time(dateTime);
    }
}
