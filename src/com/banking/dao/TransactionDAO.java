package com.banking.dao;

import com.banking.model.Transaction;
import com.banking.model.TransactionType;
import com.banking.util.DBConnection;
import com.banking.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Database operations for the transactions table (inserts and history queries). */
public class TransactionDAO {

    private static final String SELECT_SQL =
            "SELECT t.transaction_ref, t.account_id, t.related_account_id, a.account_number, "
          + "       r.account_number AS counterparty, t.transaction_type, t.amount, t.balance_after, "
          + "       t.description, t.transaction_date "
          + "FROM transactions t "
          + "JOIN accounts a ON a.account_id = t.account_id "
          + "LEFT JOIN accounts r ON r.account_id = t.related_account_id ";

    /** Inserts one transaction row inside an open database transaction. */
    public void insert(Connection conn, Transaction t) {
        String sql = "INSERT INTO transactions (transaction_ref, account_id, related_account_id, transaction_type, "
                   + "amount, balance_after, description, transaction_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.transactionRef());
            ps.setInt(2, t.accountId());
            if (t.relatedAccountId() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, t.relatedAccountId());
            }
            ps.setString(4, t.type().name());
            ps.setBigDecimal(5, t.amount());
            ps.setBigDecimal(6, t.balanceAfter());
            ps.setString(7, t.description());
            ps.setTimestamp(8, Timestamp.valueOf(t.transactionDate()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not record the transaction", e);
        }
    }

    /**
     * Searches transactions. Any filter that is null is ignored.
     * accountId: one account only (null = all accounts, used by the admin).
     * from / to: inclusive date range. type: DEPOSIT, WITHDRAWAL, etc.
     */
    public List<Transaction> search(Integer accountId, LocalDate from, LocalDate to, TransactionType type) {
        StringBuilder sql = new StringBuilder(SELECT_SQL).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (accountId != null) {
            sql.append("AND t.account_id = ? ");
            params.add(accountId);
        }
        if (from != null) {
            sql.append("AND t.transaction_date >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }
        if (to != null) {
            sql.append("AND t.transaction_date < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }
        if (type != null) {
            sql.append("AND t.transaction_type = ? ");
            params.add(type.name());
        }
        sql.append("ORDER BY t.transaction_date DESC, t.transaction_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load transactions", e);
        }
    }

    private Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(rs.getString("transaction_ref"), rs.getInt("account_id"),
                rs.getObject("related_account_id", Integer.class), rs.getString("account_number"),
                rs.getString("counterparty"), TransactionType.valueOf(rs.getString("transaction_type")),
                rs.getBigDecimal("amount"), rs.getBigDecimal("balance_after"), rs.getString("description"),
                rs.getTimestamp("transaction_date").toLocalDateTime());
    }
}
