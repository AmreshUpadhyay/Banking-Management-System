package com.banking.service;

import com.banking.model.Admin;
import com.banking.model.User;

/** Remembers who is logged in for the current run of the application. */
public final class SessionManager {

    private static User currentUser;
    private static Admin currentAdmin;

    private SessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public static void setCurrentAdmin(Admin admin) {
        currentAdmin = admin;
    }

    /** Ends the current session (logout). */
    public static void clear() {
        currentUser = null;
        currentAdmin = null;
    }
}
