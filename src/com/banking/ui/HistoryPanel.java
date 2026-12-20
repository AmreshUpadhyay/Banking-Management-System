package com.banking.ui;

import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.service.SessionManager;
import com.banking.service.TransactionService;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;
import com.banking.util.FormatUtil;
import com.banking.util.ReceiptGenerator;
import com.banking.util.ValidationUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Transaction history for one account, with date and type filters and receipt generation. */
public class HistoryPanel extends JPanel {

    private static final String[] COLUMNS = {"Transaction ID", "Date", "Time", "Type", "Amount",
            "Balance After", "Counterparty", "Description"};
    private static final String ALL_TYPES = "ALL";

    private final TransactionService transactionService = new TransactionService();
    private final AccountSelector accountSelector = new AccountSelector();
    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JComboBox<String> typeBox = new JComboBox<>(
            new String[]{ALL_TYPES, "DEPOSIT", "WITHDRAWAL", "TRANSFER_IN", "TRANSFER_OUT"});
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private List<Transaction> rows = List.of();

    public HistoryPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        filters.setBackground(UIStyle.CARD);
        filters.add(new JLabel("Account:"));
        filters.add(accountSelector);
        filters.add(new JLabel("From (yyyy-mm-dd):"));
        filters.add(fromField);
        filters.add(new JLabel("To:"));
        filters.add(toField);
        filters.add(new JLabel("Type:"));
        filters.add(typeBox);

        JButton applyButton = UIStyle.createButton("Apply Filter", UIStyle.PRIMARY);
        JButton clearButton = UIStyle.createButton("Clear Filters", UIStyle.ACCENT);
        JButton receiptButton = UIStyle.createButton("Generate Receipt", UIStyle.SUCCESS);
        JPanel buttons = UIStyle.buttonBar(applyButton, clearButton, receiptButton);

        UIStyle.styleTable(table);
        JPanel card = UIStyle.card("Transaction History");
        JPanel north = new JPanel(new BorderLayout());
        north.setBackground(UIStyle.CARD);
        north.add(filters, BorderLayout.NORTH);
        north.add(buttons, BorderLayout.SOUTH);
        card.add(north, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        accountSelector.addActionListener(e -> loadHistory());
        applyButton.addActionListener(e -> loadHistory());
        clearButton.addActionListener(e -> {
            fromField.setText("");
            toField.setText("");
            typeBox.setSelectedIndex(0);
            loadHistory();
        });
        receiptButton.addActionListener(e -> generateReceipt());
    }

    /** Reloads the account list and the table using the current filters. */
    public void refresh() {
        accountSelector.reload();
        loadHistory();
    }

    private void loadHistory() {
        Account account = accountSelector.getSelectedAccount();
        tableModel.setRowCount(0);
        rows = List.of();
        if (account == null) {
            return;
        }
        try {
            LocalDate from = ValidationUtil.parseOptionalDate(fromField.getText(), "'From' date");
            LocalDate to = ValidationUtil.parseOptionalDate(toField.getText(), "'To' date");
            String selectedType = (String) typeBox.getSelectedItem();
            TransactionType type = ALL_TYPES.equals(selectedType) ? null : TransactionType.valueOf(selectedType);

            rows = transactionService.getHistory(SessionManager.getCurrentUser().userId(),
                    account.accountId(), from, to, type);
            for (Transaction t : rows) {
                tableModel.addRow(new Object[]{
                        t.transactionRef(),
                        FormatUtil.date(t.transactionDate()),
                        FormatUtil.time(t.transactionDate()),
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

    private void generateReceipt() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showError(this, "Select a transaction in the table first.");
            return;
        }
        Transaction t = rows.get(row);
        try {
            String receipt = ReceiptGenerator.buildReceipt(t, SessionManager.getCurrentUser().fullName());
            Path file = ReceiptGenerator.saveReceipt(receipt, t.transactionRef());

            JTextArea area = new JTextArea(receipt);
            area.setEditable(false);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            JOptionPane.showMessageDialog(this, new JScrollPane(area),
                    "Receipt saved to " + file.toAbsolutePath(), JOptionPane.INFORMATION_MESSAGE);
        } catch (BankingException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }
}
