package com.banking.ui;

import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.service.SessionManager;
import com.banking.service.TransactionService;
import com.banking.util.BankingException;
import com.banking.util.DataAccessException;
import com.banking.util.FormatUtil;
import com.banking.util.ValidationUtil;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;

/** Form for moving money from one of the customer's accounts to another account number. */
public class TransferPanel extends JPanel {

    private final TransactionService transactionService = new TransactionService();
    private final AccountSelector fromSelector = new AccountSelector();
    private final JLabel balanceLabel = new JLabel();
    private final JTextField toAccountField = new JTextField(22);
    private final JTextField amountField = new JTextField(22);
    private final JTextField noteField = new JTextField(22);

    public TransferPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = UIStyle.formPanel();
        UIStyle.addRow(form, 0, "From account", fromSelector);
        UIStyle.addRow(form, 1, "Balance", balanceLabel);
        UIStyle.addRow(form, 2, "To account number (12 digits)", toAccountField);
        UIStyle.addRow(form, 3, "Amount", amountField);
        UIStyle.addRow(form, 4, "Description", noteField);
        JButton transferButton = UIStyle.createButton("Transfer Money", UIStyle.ACCENT);
        UIStyle.addRow(form, 5, "", transferButton);

        JPanel card = UIStyle.card("Transfer Funds");
        card.add(form, BorderLayout.NORTH);
        add(card, BorderLayout.NORTH);

        fromSelector.addActionListener(e -> updateBalanceLabel());
        transferButton.addActionListener(e -> transfer());
    }

    /** Reloads the account list and balance. */
    public void refresh() {
        fromSelector.reload();
        updateBalanceLabel();
    }

    private void updateBalanceLabel() {
        Account account = fromSelector.getSelectedAccount();
        balanceLabel.setText(account == null ? "-" : FormatUtil.money(account.balance()));
    }

    private void transfer() {
        Account from = fromSelector.getSelectedAccount();
        if (from == null) {
            UIStyle.showError(this, "Please open an account first.");
            return;
        }
        try {
            BigDecimal amount = ValidationUtil.parseAmount(amountField.getText());
            ValidationUtil.validateAccountNumber(toAccountField.getText());
            String target = toAccountField.getText().trim();

            int choice = JOptionPane.showConfirmDialog(this,
                    "Transfer " + FormatUtil.money(amount) + " from " + from.accountNumber()
                            + " to account " + target + "?",
                    "Confirm Transfer", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }

            Transaction t = transactionService.transfer(SessionManager.getCurrentUser().userId(),
                    from.accountId(), target, amount, noteField.getText());
            UIStyle.showTransactionConfirmation(this, t);
            toAccountField.setText("");
            amountField.setText("");
            noteField.setText("");
            refresh();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }
}
