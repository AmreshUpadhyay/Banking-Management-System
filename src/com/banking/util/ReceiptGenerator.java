package com.banking.util;

import com.banking.model.Transaction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Builds a plain-text transaction receipt and saves it in the receipts/ folder. */
public final class ReceiptGenerator {

    private static final Path RECEIPT_DIR = Paths.get("receipts");
    private static final String LINE = "------------------------------------------------\n";

    private ReceiptGenerator() {
    }

    /** Builds the receipt text for one transaction from the transaction history. */
    public static String buildReceipt(Transaction t, String customerName) {
        StringBuilder sb = new StringBuilder();
        sb.append("                BANKING MANAGEMENT SYSTEM\n");
        sb.append("                   TRANSACTION RECEIPT\n");
        sb.append(LINE);
        appendRow(sb, "Transaction ID", t.transactionRef());
        appendRow(sb, "Date", FormatUtil.date(t.transactionDate()));
        appendRow(sb, "Time", FormatUtil.time(t.transactionDate()));
        appendRow(sb, "Customer", customerName);
        appendRow(sb, "Account Number", t.accountNumber());
        if (t.counterpartyNumber() != null) {
            appendRow(sb, "Counterparty Account", t.counterpartyNumber());
        }
        appendRow(sb, "Transaction Type", t.type().name());
        appendRow(sb, "Amount", FormatUtil.money(t.amount()));
        appendRow(sb, "Balance After", FormatUtil.money(t.balanceAfter()));
        appendRow(sb, "Description", t.description());
        sb.append(LINE);
        sb.append("              Thank you for banking with us.\n");
        return sb.toString();
    }

    /** Saves the receipt text to receipts/receipt_<ref>.txt and returns the file path. */
    public static Path saveReceipt(String receiptText, String transactionRef) throws BankingException {
        try {
            Files.createDirectories(RECEIPT_DIR);
            Path file = RECEIPT_DIR.resolve("receipt_" + transactionRef + ".txt");
            Files.writeString(file, receiptText, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new BankingException("Could not save the receipt file: " + e.getMessage());
        }
    }

    private static void appendRow(StringBuilder sb, String label, String value) {
        sb.append(String.format("%-22s: %s%n", label, value == null ? "-" : value));
    }
}
