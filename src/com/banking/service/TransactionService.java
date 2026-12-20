package com.banking.service;

import com.banking.dao.AccountDAO;
import com.banking.dao.TransactionDAO;
import com.banking.model.Account;
import com.banking.model.Status;
import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.util.BankingException;
import com.banking.util.DBTransaction;
import com.banking.util.FormatUtil;
import com.banking.util.IdGenerator;
import com.banking.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Deposits, withdrawals, transfers and transaction history.
 * Every balance change runs inside a database transaction with row locks,
 * so two simultaneous operations cannot overdraw an account.
 */
public class TransactionService {

    private static final int MAX_DESCRIPTION_LENGTH = 255;

    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    /** Adds money to one of the customer's accounts. */
    public Transaction deposit(int userId, int accountId, BigDecimal amount, String description)
            throws BankingException {
        ValidationUtil.checkAmount(amount);
        String note = cleanDescription(description, "Cash deposit");
        return DBTransaction.execute(conn -> {
            Account account = lockUsableAccount(conn, userId, accountId);
            BigDecimal newBalance = account.balance().add(amount);
            accountDAO.updateBalance(conn, accountId, newBalance);
            return saveEntry(conn, accountId, null, TransactionType.DEPOSIT, amount, newBalance, note);
        });
    }

    /** Takes money out of one of the customer's accounts. Fails if the balance is too low. */
    public Transaction withdraw(int userId, int accountId, BigDecimal amount, String description)
            throws BankingException {
        ValidationUtil.checkAmount(amount);
        String note = cleanDescription(description, "Cash withdrawal");
        return DBTransaction.execute(conn -> {
            Account account = lockUsableAccount(conn, userId, accountId);
            if (account.balance().compareTo(amount) < 0) {
                throw insufficientFunds(account);
            }
            BigDecimal newBalance = account.balance().subtract(amount);
            accountDAO.updateBalance(conn, accountId, newBalance);
            return saveEntry(conn, accountId, null, TransactionType.WITHDRAWAL, amount, newBalance, note);
        });
    }

    /**
     * Moves money from one of the customer's accounts to another account (identified by its number).
     * Writes a TRANSFER_OUT row for the sender and a TRANSFER_IN row for the receiver.
     * Returns the sender's row, which is used for the confirmation and receipt.
     */
    public Transaction transfer(int userId, int fromAccountId, String toAccountNumber,
                                BigDecimal amount, String description) throws BankingException {
        ValidationUtil.checkAmount(amount);
        ValidationUtil.validateAccountNumber(toAccountNumber);
        String note = cleanDescription(description, "Fund transfer");

        Account destination = accountDAO.findByNumber(toAccountNumber.trim())
                .orElseThrow(() -> new BankingException("The destination account does not exist."));
        if (destination.accountId() == fromAccountId) {
            throw new BankingException("You cannot transfer money to the same account.");
        }
        int destinationId = destination.accountId();

        return DBTransaction.execute(conn -> {
            // Lock both rows in ascending ID order so two opposite transfers cannot deadlock.
            int firstId = Math.min(fromAccountId, destinationId);
            int secondId = Math.max(fromAccountId, destinationId);
            Account first = lockAccount(conn, firstId);
            Account second = lockAccount(conn, secondId);
            Account from = (first.accountId() == fromAccountId) ? first : second;
            Account to = (first.accountId() == fromAccountId) ? second : first;

            AccountService.checkUsable(from, userId);
            if (to.status() != Status.ACTIVE) {
                throw new BankingException("The destination account is inactive.");
            }
            if (from.balance().compareTo(amount) < 0) {
                throw insufficientFunds(from);
            }

            BigDecimal fromNew = from.balance().subtract(amount);
            BigDecimal toNew = to.balance().add(amount);
            accountDAO.updateBalance(conn, from.accountId(), fromNew);
            accountDAO.updateBalance(conn, to.accountId(), toNew);

            Transaction debit = saveEntry(conn, from.accountId(), to.accountId(),
                    TransactionType.TRANSFER_OUT, amount, fromNew, note);
            saveEntry(conn, to.accountId(), from.accountId(),
                    TransactionType.TRANSFER_IN, amount, toNew, note);
            return debit;
        });
    }

    /** Returns the history of one account, optionally filtered by date range and type. */
    public List<Transaction> getHistory(int userId, int accountId, LocalDate from, LocalDate to,
                                        TransactionType type) throws BankingException {
        Account account = accountDAO.findById(accountId)
                .orElseThrow(() -> new BankingException("Account not found."));
        AccountService.checkOwnership(account, userId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BankingException("The 'From' date must be on or before the 'To' date.");
        }
        return transactionDAO.search(accountId, from, to, type);
    }

    private Account lockAccount(Connection conn, int accountId) throws BankingException {
        return accountDAO.findByIdForUpdate(conn, accountId)
                .orElseThrow(() -> new BankingException("Account not found."));
    }

    private Account lockUsableAccount(Connection conn, int userId, int accountId) throws BankingException {
        Account account = lockAccount(conn, accountId);
        AccountService.checkUsable(account, userId);
        return account;
    }

    private Transaction saveEntry(Connection conn, int accountId, Integer relatedAccountId,
                                  TransactionType type, BigDecimal amount, BigDecimal balanceAfter,
                                  String description) {
        Transaction entry = Transaction.newEntry(IdGenerator.transactionRef(), accountId, relatedAccountId,
                type, amount, balanceAfter, description, LocalDateTime.now());
        transactionDAO.insert(conn, entry);
        return entry;
    }

    private BankingException insufficientFunds(Account account) {
        return new BankingException("Insufficient balance. Available: " + FormatUtil.money(account.balance()));
    }

    private String cleanDescription(String text, String defaultText) throws BankingException {
        if (text == null || text.isBlank()) {
            return defaultText;
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new BankingException("Description must be 255 characters or fewer.");
        }
        return trimmed;
    }
}
