package com.banking.service;

import com.banking.dao.AdminDAO;
import com.banking.dao.UserDAO;
import com.banking.model.Admin;
import com.banking.model.User;
import com.banking.util.BankingException;
import com.banking.util.IdGenerator;
import com.banking.util.PasswordUtil;
import com.banking.util.ValidationUtil;

import java.time.LocalDateTime;

/** Customer registration, customer and administrator login, and logout. */
public class AuthService {

    private static final int MAX_ID_ATTEMPTS = 10;

    private final UserDAO userDAO = new UserDAO();
    private final AdminDAO adminDAO = new AdminDAO();

    /** Registers a new customer and returns the generated Customer ID. */
    public String register(String fullName, String username, String password, String confirmPassword,
                           String email, String phone, String address) throws BankingException {
        ValidationUtil.validateFullName(fullName);
        ValidationUtil.validateUsername(username);
        ValidationUtil.validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new BankingException("The two passwords do not match.");
        }
        ValidationUtil.validateEmail(email);
        ValidationUtil.validatePhone(phone);
        ValidationUtil.validateAddress(address);

        if (userDAO.findByUsername(username.trim().toLowerCase()).isPresent()) {
            throw new BankingException("That username is already taken. Please choose another.");
        }
        if (userDAO.findByEmail(email.trim().toLowerCase()).isPresent()) {
            throw new BankingException("An account with this email address already exists.");
        }

        String customerId = generateUniqueCustomerId();
        userDAO.insert(new User(0, customerId, username.trim().toLowerCase(), PasswordUtil.hash(password),
                fullName.trim(), email.trim().toLowerCase(), phone.trim(),
                address == null ? "" : address.trim(), LocalDateTime.now()));
        return customerId;
    }

    /** Logs a customer in. The error message is deliberately vague so attackers cannot tell which part was wrong. */
    public User loginCustomer(String username, String password) throws BankingException {
        ValidationUtil.requireText(username, "Username");
        ValidationUtil.requireText(password, "Password");
        User user = userDAO.findByUsername(username.trim().toLowerCase())
                .filter(u -> PasswordUtil.verify(password, u.passwordHash()))
                .orElseThrow(() -> new BankingException("Invalid username or password."));
        SessionManager.clear();
        SessionManager.setCurrentUser(user);
        return user;
    }

    /** Logs an administrator in. */
    public Admin loginAdmin(String username, String password) throws BankingException {
        ValidationUtil.requireText(username, "Username");
        ValidationUtil.requireText(password, "Password");
        Admin admin = adminDAO.findByUsername(username.trim().toLowerCase())
                .filter(a -> PasswordUtil.verify(password, a.passwordHash()))
                .orElseThrow(() -> new BankingException("Invalid administrator username or password."));
        SessionManager.clear();
        SessionManager.setCurrentAdmin(admin);
        return admin;
    }

    /** Ends the current session. */
    public void logout() {
        SessionManager.clear();
    }

    private String generateUniqueCustomerId() throws BankingException {
        for (int i = 0; i < MAX_ID_ATTEMPTS; i++) {
            String id = IdGenerator.customerId();
            if (userDAO.findByCustomerId(id).isEmpty()) {
                return id;
            }
        }
        throw new BankingException("Could not generate a unique Customer ID. Please try again.");
    }
}
