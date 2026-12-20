package com.banking.ui;

import com.banking.model.Account;
import com.banking.model.Status;
import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.model.User;
import com.banking.service.AdminService;
import com.banking.service.AuthService;
import com.banking.service.SessionManager;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;
import com.banking.util.FormatUtil;
import com.banking.util.ValidationUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Administrator console: view customers, activate or deactivate accounts, and monitor transactions. */
public class AdminDashboard extends JFrame {

    private final AdminService adminService = new AdminService();
    private final AuthService authService = new AuthService();

    private final DefaultTableModel customerModel = nonEditableModel(
            "Customer ID", "Full Name", "Username", "Email", "Phone", "Registered On");
    private final DefaultTableModel accountModel = nonEditableModel(
            "Account Number", "Customer", "Type", "Balance", "Status");
    private final DefaultTableModel transactionModel = nonEditableModel(
            "Transaction ID", "Date", "Time", "Account No.", "Type", "Amount",
            "Balance After", "Counterparty", "Description");

    private final JTable customerTable = new JTable(customerModel);
    private final JTable accountTable = new JTable(accountModel);
    private final JTable transactionTable = new JTable(transactionModel);
    private List<Account> accountRows = List.of();
    private List<Transaction> transactionRows = List.of();

    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JComboBox<String> typeBox = new JComboBox<>(
            new String[]{"ALL", "DEPOSIT", "WITHDRAWAL", "TRANSFER_IN", "TRANSFER_OUT"});

    public AdminDashboard() {
        super("Banking Management System - Admin Dashboard");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JLabel title = new JLabel("Administrator Dashboard    |    Logged in as: "
                + SessionManager.getCurrentAdmin().fullName());
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(Color.WHITE);
        JButton logoutButton = UIStyle.createButton("Logout", UIStyle.DANGER);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        header.add(title, BorderLayout.CENTER);
        header.add(logoutButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIStyle.BOLD_FONT);
        tabs.addTab("Customers", buildCustomersTab());
        tabs.addTab("Accounts", buildAccountsTab());
        tabs.addTab("Transaction Monitor", buildTransactionsTab());
        add(tabs, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> {
            authService.logout();
            new LoginFrame().setVisible(true);
            dispose();
        });

        setSize(1150, 650);
        setLocationRelativeTo(null);
        loadCustomers();
        loadAccounts();
        loadTransactions();
    }

    private static DefaultTableModel nonEditableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel buildTab(String title, JComponent content, JComponent controls) {
        JPanel card = UIStyle.card(title);
        card.add(content, BorderLayout.CENTER);
        card.add(controls, BorderLayout.SOUTH);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UIStyle.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCustomersTab() {
        UIStyle.styleTable(customerTable);
        JButton refreshButton = UIStyle.createButton("Refresh", UIStyle.ACCENT);
        refreshButton.addActionListener(e -> loadCustomers());
        return buildTab("Registered Customers", new JScrollPane(customerTable), UIStyle.buttonBar(refreshButton));
    }

    private JPanel buildAccountsTab() {
        UIStyle.styleTable(accountTable);
        JButton activateButton = UIStyle.createButton("Activate Account", UIStyle.SUCCESS);
        JButton deactivateButton = UIStyle.createButton("Deactivate Account", UIStyle.DANGER);
        JButton refreshButton = UIStyle.createButton("Refresh", UIStyle.ACCENT);
        activateButton.addActionListener(e -> changeAccountStatus(Status.ACTIVE));
        deactivateButton.addActionListener(e -> changeAccountStatus(Status.INACTIVE));
        refreshButton.addActionListener(e -> loadAccounts());
        return buildTab("All Bank Accounts", new JScrollPane(accountTable),
                UIStyle.buttonBar(activateButton, deactivateButton, refreshButton));
    }

    private JPanel buildTransactionsTab() {
        UIStyle.styleTable(transactionTable);
        JPanel filters = UIStyle.buttonBar();
        filters.add(new JLabel("From (yyyy-mm-dd):"));
        filters.add(fromField);
        filters.add(new JLabel("To:"));
        filters.add(toField);
        filters.add(new JLabel("Type:"));
        filters.add(typeBox);
        JButton applyButton = UIStyle.createButton("Apply Filter", UIStyle.PRIMARY);
        JButton clearButton = UIStyle.createButton("Clear", UIStyle.ACCENT);
        filters.add(applyButton);
        filters.add(clearButton);
        applyButton.addActionListener(e -> loadTransactions());
        clearButton.addActionListener(e -> {
            fromField.setText("");
            toField.setText("");
            typeBox.setSelectedIndex(0);
            loadTransactions();
        });

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UIStyle.CARD);
        content.add(filters, BorderLayout.NORTH);
        content.add(new JScrollPane(transactionTable), BorderLayout.CENTER);
        return buildTab("All Transactions", content, UIStyle.buttonBar());
    }

    private void loadCustomers() {
        try {
            customerModel.setRowCount(0);
            for (User u : adminService.getAllCustomers()) {
                customerModel.addRow(new Object[]{u.customerId(), u.fullName(), u.username(),
                        u.email(), u.phone(), FormatUtil.date(u.createdAt())});
            }
        } catch (DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void loadAccounts() {
        try {
            Map<Integer, User> owners = new HashMap<>();
            for (User u : adminService.getAllCustomers()) {
                owners.put(u.userId(), u);
            }
            accountRows = adminService.getAllAccounts();
            accountModel.setRowCount(0);
            for (Account a : accountRows) {
                User owner = owners.get(a.userId());
                accountModel.addRow(new Object[]{a.accountNumber(),
                        owner == null ? "Unknown" : owner.fullName(),
                        a.accountType(), FormatUtil.money(a.balance()), a.status()});
            }
        } catch (DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void loadTransactions() {
        try {
            LocalDate from = ValidationUtil.parseOptionalDate(fromField.getText(), "'From' date");
            LocalDate to = ValidationUtil.parseOptionalDate(toField.getText(), "'To' date");
            String selected = (String) typeBox.getSelectedItem();
            TransactionType type = "ALL".equals(selected) ? null : TransactionType.valueOf(selected);

            transactionRows = adminService.monitorTransactions(from, to, type);
            transactionModel.setRowCount(0);
            for (Transaction t : transactionRows) {
                transactionModel.addRow(new Object[]{
                        t.transactionRef(),
                        FormatUtil.date(t.transactionDate()),
                        FormatUtil.time(t.transactionDate()),
                        t.accountNumber(),
                        t.type(),
                        FormatUtil.money(t.amount()),
                        FormatUtil.money(t.balanceAfter()),
                        t.counterpartyNumber() == null ? "-" : t.counterpartyNumber(),
                        t.description()
                });
            }
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void changeAccountStatus(Status status) {
        int row = accountTable.getSelectedRow();
        if (row < 0) {
            UIStyle.showError(this, "Select an account in the table first.");
            return;
        }
        Account account = accountRows.get(row);
        try {
            adminService.setAccountStatus(account.accountId(), status);
            UIStyle.showInfo(this, "Account " + account.accountNumber() + " is now " + status + ".");
            loadAccounts();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }
}
