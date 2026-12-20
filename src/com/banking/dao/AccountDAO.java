package com.banking.dao;

import com.banking.model.Account;
import com.banking.model.AccountType;
import com.banking.model.Status;
import com.banking.util.DBConnection;
import com.banking.util.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database operations for the accounts table.
 * Methods that take a Connection are meant to be called inside a DBTransaction.
 */
public class AccountDAO {

    private static final String SELECT_SQL =
            "SELECT account_id, account_number, user_id, account_type, balance, status, created_at "
          + "FROM accounts ";

    /** Inserts an account inside an open transaction and returns the generated account_id. */
    public int insert(Connection conn, Account account) {
        String sql = "INSERT INTO accounts (account_number, user_id, account_type, balance, status, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?) RETURNING account_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, account.accountNumber());
            ps.setInt(2, account.userId());
            ps.setString(3, account.accountType().name());
            ps.setBigDecimal(4, account.balance());
            ps.setString(5, account.status().name());
            ps.setTimestamp(6, Timestamp.valueOf(account.createdAt()));
            try (ResultSet keys = ps.executeQuery()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the account", e);
        }
    }

    public Optional<Account> findById(int accountId) {
        try (Connection conn = DBConnection.getConnection()) {
            return queryOne(conn, SELECT_SQL + "WHERE account_id = ?", accountId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load account", e);
        }
    }

    public Optional<Account> findByNumber(String accountNumber) {
        try (Connection conn = DBConnection.getConnection()) {
            return queryOne(conn, SELECT_SQL + "WHERE account_number = ?", accountNumber);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load account", e);
        }
    }

    /** Reads the account with a row lock (SELECT ... FOR UPDATE). Must be used inside a transaction. */
    public Optional<Account> findByIdForUpdate(Connection conn, int accountId) {
        try {
            return queryOne(conn, SELECT_SQL + "WHERE account_id = ? FOR UPDATE", accountId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not lock the account", e);
        }
    }

    public List<Account> findByUserId(int userId) {
        return queryList(SELECT_SQL + "WHERE user_id = ? ORDER BY account_id", userId);
    }

    public List<Account> findAll() {
        return queryList(SELECT_SQL + "ORDER BY account_id");
    }

    /** Sets a new balance. Must be used inside a transaction. */
    public void updateBalance(Connection conn, int accountId, BigDecimal newBalance) {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = ? WHERE account_id = ?")) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the balance", e);
        }
    }

    public void updateStatus(int accountId, Status status) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET status = ? WHERE account_id = ?")) {
            ps.setString(1, status.name());
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the account status", e);
        }
    }

    private Optional<Account> queryOne(Connection conn, String sql, Object... params) throws SQLException {
        List<Account> rows = query(conn, sql, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private List<Account> queryList(String sql, Object... params) {
        try (Connection conn = DBConnection.getConnection()) {
            return query(conn, sql, params);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load accounts", e);
        }
    }

    private List<Account> query(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Account> accounts = new ArrayList<>();
                while (rs.next()) {
                    accounts.add(map(rs));
                }
                return accounts;
            }
        }
    }

    private Account map(ResultSet rs) throws SQLException {
        return new Account(rs.getInt("account_id"), rs.getString("account_number"), rs.getInt("user_id"),
                AccountType.valueOf(rs.getString("account_type")), rs.getBigDecimal("balance"),
                Status.valueOf(rs.getString("status")), rs.getTimestamp("created_at").toLocalDateTime());
    }
}
