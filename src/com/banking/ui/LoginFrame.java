package com.banking.ui;

import com.banking.service.AuthService;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;

import javax.swing.*;
import java.awt.*;

/** Start-up screen: customer login, administrator login, and link to registration. */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JCheckBox adminCheckBox = new JCheckBox("Login as administrator");

    public LoginFrame() {
        super("Banking Management System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UIStyle.BACKGROUND);

        JLabel banner = new JLabel("BANKING MANAGEMENT SYSTEM", SwingConstants.CENTER);
        banner.setFont(new Font("SansSerif", Font.BOLD, 18));
        banner.setForeground(Color.WHITE);
        banner.setBorder(BorderFactory.createEmptyBorder(18, 10, 18, 10));
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.PRIMARY);
        header.add(banner, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JPanel form = UIStyle.formPanel();
        UIStyle.addRow(form, 0, "Username", usernameField);
        UIStyle.addRow(form, 1, "Password", passwordField);
        UIStyle.addRow(form, 2, "", adminCheckBox);

        JButton loginButton = UIStyle.createButton("Login", UIStyle.PRIMARY);
        JButton registerButton = UIStyle.createButton("New Customer? Register", UIStyle.ACCENT);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setBackground(UIStyle.CARD);
        buttons.add(loginButton);
        buttons.add(registerButton);

        JPanel card = UIStyle.card("Sign In");
        card.add(form, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(UIStyle.BACKGROUND);
        center.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        center.add(card);
        add(center, BorderLayout.CENTER);

        loginButton.addActionListener(e -> handleLogin());
        passwordField.addActionListener(e -> handleLogin()); // pressing Enter also logs in
        registerButton.addActionListener(e -> {
            dispose();
            new RegisterFrame().setVisible(true);
        });

        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        try {
            if (adminCheckBox.isSelected()) {
                authService.loginAdmin(username, password);
                openDashboard(new AdminDashboard());
            } else {
                authService.loginCustomer(username, password);
                openDashboard(new CustomerDashboard());
            }
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
            passwordField.setText("");
        }
    }

    private void openDashboard(JFrame dashboard) {
        dashboard.setVisible(true);
        dispose();
    }
}
