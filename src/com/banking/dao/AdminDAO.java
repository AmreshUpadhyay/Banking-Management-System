package com.banking.dao;

import com.banking.model.Admin;
import com.banking.util.DBConnection;
import com.banking.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Database operations for the admin table. */
public class AdminDAO {

    public Optional<Admin> findByUsername(String username) {
        String sql = "SELECT admin_id, username, password_hash, full_name FROM admin WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Admin(rs.getInt("admin_id"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("full_name")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the administrator", e);
        }
    }
}
