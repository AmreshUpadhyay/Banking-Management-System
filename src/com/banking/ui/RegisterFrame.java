package com.banking.ui;

import com.banking.service.AuthService;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;

import javax.swing.*;
import java.awt.*;

/** Screen where a new customer creates a login and receives a Customer ID. */
public class RegisterFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField fullNameField = new JTextField(22);
    private final JTextField usernameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JTextField addressField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmField = new JPasswordField(22);

    public RegisterFrame() {
        super("Banking Management System - Register");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UIStyle.BACKGROUND);

        JPanel form = UIStyle.formPanel();
        UIStyle.addRow(form, 0, "Full name", fullNameField);
        UIStyle.addRow(form, 1, "Username", usernameField);
        UIStyle.addRow(form, 2, "Email", emailField);
        UIStyle.addRow(form, 3, "Phone", phoneField);
        UIStyle.addRow(form, 4, "Address", addressField);
        UIStyle.addRow(form, 5, "Password", passwordField);
        UIStyle.addRow(form, 6, "Confirm password", confirmField);
        JLabel hint = new JLabel("8-64 characters with upper case, lower case, a digit and a special character.");
        hint.setFont(new Font("SansSerif", Font.ITALIC, 11));
        UIStyle.addRow(form, 7, "", hint);

        JButton registerButton = UIStyle.createButton("Register", UIStyle.SUCCESS);
        JButton backButton = UIStyle.createButton("Back to Login", UIStyle.ACCENT);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setBackground(UIStyle.CARD);
        buttons.add(registerButton);
        buttons.add(backButton);

        JPanel card = UIStyle.card("Create Customer Account");
        card.add(form, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(UIStyle.BACKGROUND);
        center.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        center.add(card);
        add(center, BorderLayout.CENTER);

        registerButton.addActionListener(e -> handleRegister());
        backButton.addActionListener(e -> goToLogin());

        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void handleRegister() {
        try {
            String customerId = authService.register(fullNameField.getText(), usernameField.getText(),
                    new String(passwordField.getPassword()), new String(confirmField.getPassword()),
                    emailField.getText(), phoneField.getText(), addressField.getText());
            UIStyle.showInfo(this, "Registration successful!\n\nYour Customer ID is: " + customerId
                    + "\n\nPlease log in and open your first account.");
            goToLogin();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
            passwordField.setText("");
            confirmField.setText("");
        }
    }

    private void goToLogin() {
        new LoginFrame().setVisible(true);
        dispose();
    }
}
