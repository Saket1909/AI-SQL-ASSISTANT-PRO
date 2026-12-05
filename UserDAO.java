package com.aisqlassistant.database;

import com.aisqlassistant.model.User;
import com.aisqlassistant.utils.PasswordUtil;

import java.sql.*;

/**
 * Data access object for the `users` table. Handles registration and
 * authentication lookups. Passwords are never stored or compared in plaintext.
 */
public class UserDAO {

    private final DatabaseManager dbManager = DatabaseManager.getInstance();

    /**
     * Registers a new user.
     * @return null on success, or an error message if the username is taken / invalid.
     */
    public String register(String username, String plainPassword) {
        if (username == null || username.trim().length() < 3) {
            return "Username must be at least 3 characters long.";
        }
        String strengthError = PasswordUtil.validateStrength(plainPassword);
        if (strengthError != null) {
            return strengthError;
        }

        String checkSql = "SELECT id FROM users WHERE username = ?";
        String insertSql = "INSERT INTO users (username, password_hash, salt) VALUES (?, ?, ?)";

        try (Connection conn = dbManager.getConnection()) {
            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setString(1, username);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        return "Username already exists.";
                    }
                }
            }

            String salt = PasswordUtil.generateSalt();
            String hash = PasswordUtil.hash(plainPassword, salt);

            try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
                insert.setString(1, username);
                insert.setString(2, hash);
                insert.setString(3, salt);
                insert.executeUpdate();
            }
            return null; // success
        } catch (SQLException e) {
            return "Database error during registration: " + e.getMessage();
        }
    }

    /**
     * Authenticates a user.
     * @return the User object if credentials are valid, otherwise null.
     */
    public User login(String username, String plainPassword) {
        String sql = "SELECT id, username, password_hash, salt FROM users WHERE username = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    String salt = rs.getString("salt");
                    if (PasswordUtil.verify(plainPassword, salt, storedHash)) {
                        User user = new User();
                        user.setId(rs.getInt("id"));
                        user.setUsername(rs.getString("username"));
                        return user;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Login query failed: " + e.getMessage());
        }
        return null;
    }
}
