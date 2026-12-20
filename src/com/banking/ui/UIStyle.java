package com.banking.ui;

import com.banking.model.Transaction;
import com.banking.util.FormatUtil;

import javax.swing.*;
import java.awt.*;

/** Colours, fonts and small factory methods so every screen looks consistent. */
public final class UIStyle {

    public static final Color PRIMARY = new Color(0x1F4E79);
    public static final Color ACCENT = new Color(0x2E86C1);
    public static final Color SUCCESS = new Color(0x1E8449);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color BACKGROUND = new Color(0xF2F4F7);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x2C3E50);
    public static final Color BORDER = new Color(0xD5DBDB);

    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD_FONT = new Font("SansSerif", Font.BOLD, 13);

    private UIStyle() {
    }

    /** Creates a flat coloured button with white text. */
    public static JButton createButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(BOLD_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        return button;
    }

    /** A white panel for label/field forms. Add rows with addRow. */
    public static JPanel formPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CARD);
        return panel;
    }

    /** Adds one "label : field" row to a form panel created by formPanel. */
    public static void addRow(JPanel panel, int row, String labelText, JComponent field) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = row;
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel label = new JLabel(labelText);
        label.setFont(BODY_FONT);
        gbc.gridx = 0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = (field instanceof JButton) ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
        panel.add(field, gbc);
    }

    /** A white card with a titled border. */
    public static JPanel card(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDER), title),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        return panel;
    }

    /** A row of buttons, left aligned on a white background. */
    public static JPanel buttonBar(JButton... buttons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        bar.setBackground(CARD);
        for (JButton button : buttons) {
            bar.add(button);
        }
        return bar;
    }

    /** Applies the standard look to a table. */
    public static void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setRowHeight(26);
        table.setSelectionBackground(new Color(0xD6EAF8));
        table.setSelectionForeground(TEXT);
        table.getTableHeader().setFont(BOLD_FONT);
        table.getTableHeader().setBackground(PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Confirmation shown after every successful deposit, withdrawal or transfer. */
    public static void showTransactionConfirmation(Component parent, Transaction t) {
        String text = "Transaction completed successfully.\n\n"
                + "Transaction ID : " + t.transactionRef() + "\n"
                + "Type           : " + t.type() + "\n"
                + "Amount         : " + FormatUtil.money(t.amount()) + "\n"
                + "Balance after  : " + FormatUtil.money(t.balanceAfter()) + "\n\n"
                + "You can generate a receipt from the Transaction History tab.";
        JOptionPane.showMessageDialog(parent, text, "Transaction Confirmation", JOptionPane.INFORMATION_MESSAGE);
    }
}
