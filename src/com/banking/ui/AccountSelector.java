package com.banking.ui;

import com.banking.model.Account;
import com.banking.service.AccountService;
import com.banking.service.SessionManager;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Drop-down list of the logged-in customer's accounts.
 * reload() fetches the latest accounts and keeps the current selection.
 */
public class AccountSelector extends JComboBox<Account> {

    private final AccountService accountService = new AccountService();

    public AccountSelector() {
        setFont(UIStyle.BODY_FONT);
        setPreferredSize(new Dimension(260, 28));
    }

    public void reload() {
        Account previous = getSelectedAccount();
        List<Account> accounts = accountService.getAccounts(SessionManager.getCurrentUser().userId());
        setModel(new DefaultComboBoxModel<>(accounts.toArray(new Account[0])));
        for (int i = 0; i < accounts.size(); i++) {
            if (previous != null && accounts.get(i).accountId() == previous.accountId()) {
                setSelectedIndex(i);
                break;
            }
        }
    }

    /** The selected account, or null if the customer has no accounts. */
    public Account getSelectedAccount() {
        return (Account) getSelectedItem();
    }
}
