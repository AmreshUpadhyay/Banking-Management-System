package com.banking.dao;

import com.banking.model.User;
import com.banking.util.DBConnection;
import com.banking.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the users table. Every query uses PreparedStatement. */
public class UserDAO {

    private static final String SELECT_SQL =
            "SELECT user_id, customer_id, username, password_hash, full_name, email, phone, address, created_at "
          + "FROM users ";

    /** Inserts a new customer. The userId of the argument is ignored (it is auto-generated). */
    public void insert(User user) {
        String sql = "INSERT INTO users (customer_id, username, password_hash, full_name, email, phone, address, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.customerId());
            ps.setString(2, user.username());
            ps.setString(3, user.passwordHash());
            ps.setString(4, user.fullName());
            ps.setString(5, user.email());
            ps.setString(6, user.phone());
            ps.setString(7, user.address());
            ps.setTimestamp(8, Timestamp.valueOf(user.createdAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the new customer", e);
        }
    }

    public Optional<User> findByUsername(String username) {
        return findOne("username = ?", username);
    }

    public Optional<User> findByEmail(String email) {
        return findOne("email = ?", email);
    }

    public Optional<User> findByCustomerId(String customerId) {
        return findOne("customer_id = ?", customerId);
    }

    public Optional<User> findById(int userId) {
        return findOne("user_id = ?", userId);
    }

    /** All customers, sorted by name (used by the admin dashboard). */
    public List<User> findAll() {
        String sql = SELECT_SQL + "ORDER BY full_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load customers", e);
        }
    }

    /** Updates the editable profile fields of one customer. */
    public void updateProfile(int userId, String fullName, String email, String phone, String address) {
        String sql = "UPDATE users SET full_name = ?, email = ?, phone = ?, address = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, address);
            ps.setInt(5, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update customer details", e);
        }
    }

    /** The condition is a fixed string written in this class; only the value comes from the user. */
    private Optional<User> findOne(String condition, Object value) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_SQL + "WHERE " + condition)) {
            ps.setObject(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load customer", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("customer_id"), rs.getString("username"),
                rs.getString("password_hash"), rs.getString("full_name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("address"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
