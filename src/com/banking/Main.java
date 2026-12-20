package com.banking;

import com.banking.ui.LoginFrame;
import com.banking.util.DBConnection;

import javax.swing.*;

/**
 * Application entry point. Checks the database connection, then opens the login screen.
 * Swing windows must be created on the Event Dispatch Thread, so everything runs inside invokeLater.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to the default look and feel.
            }
            if (!DBConnection.testConnection()) {
                JOptionPane.showMessageDialog(null,
                        "Could not connect to PostgreSQL.\n\n"
                                + "1. Make sure the PostgreSQL server is running.\n"
                                + "2. Check the settings in config/db.properties.\n"
                                + "3. Make sure the database was created from database/banking_management_system.sql.",
                        "Database Connection Failed", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
