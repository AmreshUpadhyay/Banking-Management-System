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

/** Deposit and withdrawal forms for the selected account. */
public class OperationsPanel extends JPanel {

    private final TransactionService transactionService = new TransactionService();
    private final AccountSelector accountSelector = new AccountSelector();
    private final JLabel balanceLabel = new JLabel();
    private final JTextField depositAmountField = new JTextField(12);
    private final JTextField depositNoteField = new JTextField(12);
    private final JTextField withdrawAmountField = new JTextField(12);
    private final JTextField withdrawNoteField = new JTextField(12);

    public OperationsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = UIStyle.buttonBar();
        top.add(new JLabel("Account:"));
        top.add(accountSelector);
        top.add(balanceLabel);
        add(top, BorderLayout.NORTH);

        JButton depositButton = UIStyle.createButton("Deposit", UIStyle.SUCCESS);
        JButton withdrawButton = UIStyle.createButton("Withdraw", UIStyle.DANGER);
        JPanel forms = new JPanel(new GridLayout(1, 2, 15, 0));
        forms.setBackground(UIStyle.BACKGROUND);
        forms.add(buildCard("Deposit Money", depositAmountField, depositNoteField, depositButton));
        forms.add(buildCard("Withdraw Money", withdrawAmountField, withdrawNoteField, withdrawButton));
        add(forms, BorderLayout.CENTER);

        accountSelector.addActionListener(e -> updateBalanceLabel());
        depositButton.addActionListener(e -> deposit());
        withdrawButton.addActionListener(e -> withdraw());
    }

    /** Reloads the account list and balance. */
    public void refresh() {
        accountSelector.reload();
        updateBalanceLabel();
    }

    private JPanel buildCard(String title, JTextField amount, JTextField note, JButton button) {
        JPanel form = UIStyle.formPanel();
        UIStyle.addRow(form, 0, "Amount", amount);
        UIStyle.addRow(form, 1, "Description", note);
        UIStyle.addRow(form, 2, "", button);
        JPanel card = UIStyle.card(title);
        card.add(form, BorderLayout.NORTH);
        return card;
    }

    private void updateBalanceLabel() {
        Account account = accountSelector.getSelectedAccount();
        balanceLabel.setText(account == null
                ? "No account yet. Open one in the My Accounts tab."
                : "Available balance: " + FormatUtil.money(account.balance()));
    }

    private void deposit() {
        Account account = accountSelector.getSelectedAccount();
        if (account == null) {
            UIStyle.showError(this, "Please open an account first.");
            return;
        }
        try {
            BigDecimal amount = ValidationUtil.parseAmount(depositAmountField.getText());
            Transaction t = transactionService.deposit(SessionManager.getCurrentUser().userId(),
                    account.accountId(), amount, depositNoteField.getText());
            UIStyle.showTransactionConfirmation(this, t);
            depositAmountField.setText("");
            depositNoteField.setText("");
            refresh();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }

    private void withdraw() {
        Account account = accountSelector.getSelectedAccount();
        if (account == null) {
            UIStyle.showError(this, "Please open an account first.");
            return;
        }
        try {
            BigDecimal amount = ValidationUtil.parseAmount(withdrawAmountField.getText());
            Transaction t = transactionService.withdraw(SessionManager.getCurrentUser().userId(),
                    account.accountId(), amount, withdrawNoteField.getText());
            UIStyle.showTransactionConfirmation(this, t);
            withdrawAmountField.setText("");
            withdrawNoteField.setText("");
            refresh();
        } catch (BankingException | DataAccessException ex) {
            UIStyle.showError(this, ex.getMessage());
        }
    }
}
