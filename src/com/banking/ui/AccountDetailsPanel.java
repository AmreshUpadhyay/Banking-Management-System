package com.banking.ui;

import com.banking.model.Account;
import com.banking.model.AccountType;
import com.banking.model.User;
import com.banking.service.AccountService;
import com.banking.service.SessionManager;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;
import com.banking.util.FormatUtil;
import com.banking.util.ValidationUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;

/** Shows the customer's accounts, opens new accounts, and updates personal details. */
public class AccountDetailsPanel extends JPanel {

    private static final String[] COLUMNS = {"Account Number", "Type", "Balance", "Status", "Opened On"};

    private final AccountService accountService = new AccountService();
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable accountTable = new JTable(tableModel);
    private List<Account> accounts = List.of();

    private final JLabel customerIdLabel = new JLabel();
    private final JLabel usernameLabel = new JLabel();
    private final JTextField fullNameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JTextField addressField = new JTextField(22);

    public AccountDetailsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        UIStyle.styleTable(accountTable);
        JButton openButton = UIStyle.createButton("Open New Account", UIStyle.SUCCESS);
        JButton refreshButton = UIStyle.createButton("Refresh Balances", UIStyle.ACCENT);
        JPanel accountsCard = UIStyle.card("My Accounts (double-click a row for details)");
        accountsCard.add(new JScrollPane(accountTable), BorderLayout.CENTER);
        accountsCard.add(UIStyle.buttonBar(openButton, refreshButton), BorderLayout.SOUTH);
        add(accountsCard, BorderLayout.CENTER);

        JPanel profileForm = UIStyle.formPanel();
        UIStyle.addRow(profileForm, 0, "Customer ID", customerIdLabel);
        UIStyle.addRow(profileForm, 1, "Username", usernameLabel);
        UIStyle.addRow(profileForm, 2, "Full name", fullNameField);
        UIStyle.addRow(profileForm, 3, "Email", emailField);
        UIStyle.addRow(profileForm, 4, "Phone", phoneField);
        UIStyle.addRow(profileForm, 5, "Address", addressField);
        JButton updateButton = UIStyle.createButton("Update Information", UIStyle.PRIMARY);
        UIStyle.addRow(profileForm, 6, "", updateButton);
        JPanel profileCard = UIStyle.card("Customer Information");
        profileCard.add(profileForm, BorderLayout.CENTER);
        add(profileCard, BorderLayout.SOUTH);

        openButton.addActionListener(e -> openNewAccount());
        refreshButton.addActionListener(e -> refresh());
        updateButton.addActionListener(e -> updateProfile());
        accountTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetails();
                }
            }
        });

        loadProfileFields();
        refresh();
    }

    /** Reloads the account table with the latest balances. */
    public void refresh() {
        accounts = accountService.getAccounts(SessionManager.getCurrentUser().userId());
        tableModel.setRowCount(0);
        for (Account a : accounts) {
            tableModel.addRow(new Object[]{a.accountNumber(), a.accountType(), FormatUtil.money(a.balance()),
                    a.status(), FormatUtil.date(a.createdAt())});
        }
    }

    private void loadProfileFields() {
        User user = SessionManager.getCurrentUser();
        customerIdLabel.setText(user.customerId());
        usernameLabel.setText(user.username());
        fullNameField.setText(user.fullName());
        emailField.setText(user.email());
        phoneField.setText(user.phone());
        addressField.setText(user.address());
    }

    private void showDetails() {
        int row = accountTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        Account a = accounts.get(row);
        String text = "Account Number : " + a.accountNumber() + "\n"
                + "Account Type   : " + a.accountType() + "\n"
                + "Balance        : " + FormatUtil.money(a.balance()) + "\n"
                + "Status         : " + a.status() + "\n"
                + "Opened On      : " + FormatUtil.dateTime(a.createdAt());
        JOptionPane.showMessageDialog(this, text, "Account Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void openNewAccount() {
        JComboBox<AccountType> typeBox = new JComboBox<>(AccountType.values());
        JTextField depositField = new JTextField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Account type:"));
        form.add(typeBox);
        form.add(new JLabel("Initial deposit (optional):"));
        form.add(depositField);

        int choice = JOptionPane.showConfirmDialog(this, form, "Open New Account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            BigDecimal initial = depositField.getText().isBlank()
                    ? BigDecimal.ZERO
                    : ValidationUtil.parseAmount(depositField.getText());
            Account created = accountService.openAccount(SessionManager.getCurrentUser().userId(),
                    (AccountType) typeBox.getSelectedItem(), initial);
            UIStyle.showInfo(this, "Account opened successfully.\nAccount number: " + created.accountNumber());
            refresh();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void updateProfile() {
        try {
            accountService.updateCustomerInfo(SessionManager.getCurrentUser().userId(),
                    fullNameField.getText(), emailField.getText(), phoneField.getText(), addressField.getText());
            UIStyle.showInfo(this, "Your information has been updated.");
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }
}
