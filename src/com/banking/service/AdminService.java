package com.banking.service;

import com.banking.dao.AccountDAO;
import com.banking.dao.TransactionDAO;
import com.banking.dao.UserDAO;
import com.banking.model.Account;
import com.banking.model.Status;
import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.model.User;
import com.banking.util.BankingException;

import java.time.LocalDate;
import java.util.List;

/** Operations available only to the bank administrator. */
public class AdminService {

    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    public List<User> getAllCustomers() {
        return userDAO.findAll();
    }

    public List<Account> getAllAccounts() {
        return accountDAO.findAll();
    }

    /** Activates or deactivates a bank account. Inactive accounts cannot be used for operations. */
    public void setAccountStatus(int accountId, Status status) throws BankingException {
        accountDAO.findById(accountId).orElseThrow(() -> new BankingException("Account not found."));
        accountDAO.updateStatus(accountId, status);
    }

    /** Lists transactions from all accounts, with optional date and type filters. */
    public List<Transaction> monitorTransactions(LocalDate from, LocalDate to, TransactionType type)
            throws BankingException {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BankingException("The 'From' date must be on or before the 'To' date.");
        }
        return transactionDAO.search(null, from, to, type);
    }
}
