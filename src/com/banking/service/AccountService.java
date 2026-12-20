package com.banking.service;

import com.banking.dao.AccountDAO;
import com.banking.dao.TransactionDAO;
import com.banking.dao.UserDAO;
import com.banking.model.Account;
import com.banking.model.AccountType;
import com.banking.model.Status;
import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.model.User;
import com.banking.util.BankingException;
import com.banking.util.DBTransaction;
import com.banking.util.IdGenerator;
import com.banking.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Account creation, account lookup, and customer profile updates. */
public class AccountService {

    private static final int MAX_ACCOUNTS_PER_CUSTOMER = 5;
    private static final int MAX_ID_ATTEMPTS = 10;

    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO userDAO = new UserDAO();

    /**
     * Opens a new account for a customer. If an opening deposit is given, the
     * account row and its first deposit are saved in one database transaction.
     */
    public Account openAccount(int userId, AccountType type, BigDecimal initialDeposit) throws BankingException {
        if (type == null) {
            throw new BankingException("Please select an account type.");
        }
        if (accountDAO.findByUserId(userId).size() >= MAX_ACCOUNTS_PER_CUSTOMER) {
            throw new BankingException("You can have at most " + MAX_ACCOUNTS_PER_CUSTOMER + " accounts.");
        }
        BigDecimal opening = (initialDeposit == null) ? BigDecimal.ZERO : initialDeposit;
        if (opening.signum() > 0) {
            ValidationUtil.checkAmount(opening);
        }

        String number = generateUniqueAccountNumber();
        LocalDateTime now = LocalDateTime.now();
        return DBTransaction.execute(conn -> {
            int accountId = accountDAO.insert(conn,
                    new Account(0, number, userId, type, opening, Status.ACTIVE, now));
            if (opening.signum() > 0) {
                transactionDAO.insert(conn, Transaction.newEntry(IdGenerator.transactionRef(), accountId, null,
                        TransactionType.DEPOSIT, opening, opening, "Initial deposit", now));
            }
            return new Account(accountId, number, userId, type, opening, Status.ACTIVE, now);
        });
    }

    /** All accounts owned by one customer. */
    public List<Account> getAccounts(int userId) {
        return accountDAO.findByUserId(userId);
    }

    /** Updates the customer's personal details after validating them. Also refreshes the session. */
    public User updateCustomerInfo(int userId, String fullName, String email, String phone,
                                   String address) throws BankingException {
        ValidationUtil.validateFullName(fullName);
        ValidationUtil.validateEmail(email);
        ValidationUtil.validatePhone(phone);
        ValidationUtil.validateAddress(address);

        boolean emailUsedByOther = userDAO.findByEmail(email.trim().toLowerCase())
                .filter(u -> u.userId() != userId)
                .isPresent();
        if (emailUsedByOther) {
            throw new BankingException("That email address is already used by another customer.");
        }
        userDAO.updateProfile(userId, fullName.trim(), email.trim().toLowerCase(), phone.trim(),
                address == null ? "" : address.trim());

        User updated = userDAO.findById(userId).orElseThrow(() -> new BankingException("Customer not found."));
        SessionManager.setCurrentUser(updated);
        return updated;
    }

    /** Throws if the account does not belong to this customer. */
    public static void checkOwnership(Account account, int userId) throws BankingException {
        if (account.userId() != userId) {
            // Same message as "not found" so one customer cannot discover another customer's accounts.
            throw new BankingException("Account not found.");
        }
    }

    /** Throws if the account is not owned by this customer or is not active. */
    public static void checkUsable(Account account, int userId) throws BankingException {
        checkOwnership(account, userId);
        if (account.status() != Status.ACTIVE) {
            throw new BankingException("This account is inactive. Please contact the bank.");
        }
    }

    private String generateUniqueAccountNumber() throws BankingException {
        for (int i = 0; i < MAX_ID_ATTEMPTS; i++) {
            String number = IdGenerator.accountNumber();
            if (accountDAO.findByNumber(number).isEmpty()) {
                return number;
            }
        }
        throw new BankingException("Could not generate a unique account number. Please try again.");
    }
}
