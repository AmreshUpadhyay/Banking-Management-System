package com.banking.ui;

import com.banking.model.User;
import com.banking.service.AuthService;
import com.banking.service.SessionManager;
import com.banking.util.DataAccessException;

import javax.swing.*;
import java.awt.*;

/** Main window for a logged-in customer. Each tab is a separate panel. */
public class CustomerDashboard extends JFrame {

    private final AuthService authService = new AuthService();
    private final JLabel welcomeLabel = new JLabel();
    private final AccountDetailsPanel accountPanel = new AccountDetailsPanel();
    private final OperationsPanel operationsPanel = new OperationsPanel();
    private final TransferPanel transferPanel = new TransferPanel();
    private final HistoryPanel historyPanel = new HistoryPanel();

    public CustomerDashboard() {
        super("Banking Management System - Customer Dashboard");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        welcomeLabel.setForeground(Color.WHITE);
        JButton logoutButton = UIStyle.createButton("Logout", UIStyle.DANGER);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        header.add(welcomeLabel, BorderLayout.CENTER);
        header.add(logoutButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIStyle.BOLD_FONT);
        tabs.addTab("My Accounts", accountPanel);
        tabs.addTab("Deposit & Withdraw", operationsPanel);
        tabs.addTab("Transfer Funds", transferPanel);
        tabs.addTab("Transaction History", historyPanel);
        tabs.addChangeListener(e -> refreshAll()); // reload data whenever the user switches tabs
        add(tabs, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> logout());
        setSize(1000, 650);
        setLocationRelativeTo(null);
        refreshAll();
    }

    private void refreshAll() {
        try {
            User user = SessionManager.getCurrentUser();
            welcomeLabel.setText("Welcome, " + user.fullName() + "    |    Customer ID: " + user.customerId());
            accountPanel.refresh();
            operationsPanel.refresh();
            transferPanel.refresh();
            historyPanel.refresh();
        } catch (DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void logout() {
        authService.logout();
        new LoginFrame().setVisible(true);
        dispose();
    }
}
