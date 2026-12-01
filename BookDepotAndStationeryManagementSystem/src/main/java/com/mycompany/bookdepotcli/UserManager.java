/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotcli;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserManager {
        public boolean createAccount(String fullName, String username, String email, String password)
            throws SQLException {
        validateFullName(fullName);
        validateUsername(username);
        validateEmail(email);
        validatePassword(password);
        String cleanEmail = email.trim().toLowerCase();
        String checkSql = "SELECT user_id FROM users WHERE username = ? COLLATE NOCASE";
        String emailCheckSql = "SELECT user_id FROM users WHERE email = ? COLLATE NOCASE";
        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement checkStatement = connection.prepareStatement(checkSql)) {
                checkStatement.setString(1, username.trim());
                try (ResultSet result = checkStatement.executeQuery()) {
                    if (result.next()) {
                        throw new SQLException("This username already exists. Please choose another username.");
                    }
                }
            }
            try (PreparedStatement emailStatement = connection.prepareStatement(emailCheckSql)) {
                emailStatement.setString(1, cleanEmail);
                try (ResultSet result = emailStatement.executeQuery()) {
                    if (result.next()) {
                        throw new SQLException("This email is already registered. Please use another email.");
                    }
                }
            }
            String insertSql = "INSERT INTO users (full_name, username, email, password_hash) VALUES (?, ?, ?, ?)";
            try (PreparedStatement insertStatement = connection.prepareStatement(insertSql)) {
                insertStatement.setString(1, fullName.trim());
                insertStatement.setString(2, username.trim());
                insertStatement.setString(3, cleanEmail);
                insertStatement.setString(4, hashPassword(password));
                return insertStatement.executeUpdate() == 1;
            }
        }
    }
    
    public boolean login(String usernameOrEmail, String password) throws SQLException {
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            return false;
        }
        if (password == null || password.isEmpty()) {
            return false;
        }
        String sql = "SELECT user_id FROM users "
                + "WHERE (username = ? COLLATE NOCASE OR (email <> '' AND email = ? COLLATE NOCASE)) "
                + "AND password_hash = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String id = usernameOrEmail.trim();
            statement.setString(1, id);
            statement.setString(2, id);
            statement.setString(3, hashPassword(password));
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private void validateFullName(String fullName)
            throws SQLException {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new SQLException("Full name is required.");
        }
        String cleanName = fullName.trim();
        if (!cleanName.matches("[A-Za-z ]{3,50}")) {
            throw new SQLException( "Full name must contain only letters and spaces.");
        }
    }

    private void validateUsername(String username)
            throws SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new SQLException("Username is required.");
        }
        String cleanUsername = username.trim();
        if (!cleanUsername.equals(cleanUsername.toLowerCase())) {
            throw new SQLException("Username must be written in lowercase letters.");
        }
        if (!cleanUsername.matches("[a-z][a-z0-9_.@]{4,19}")) {
            throw new SQLException( "Username must start with a lowercase letter "
                    + "and contain 5 to 20 characters.\n"+ "Only lowercase letters, numbers, underscore (_), "
                    + "dot (.) and @ are allowed.\n" + "Example: hammad_123");
        }
        boolean hasNumber = false;
        boolean hasSpecial = false;
        for (int i = 0; i < cleanUsername.length(); i++) {
            char character = cleanUsername.charAt(i);
            if (Character.isDigit(character)) {
                hasNumber = true;
            }
            if (character == '_'|| character == '.'|| character == '@') {
                hasSpecial = true;
            }
        }
        if (!hasNumber || !hasSpecial) {
            throw new SQLException( "Username must contain at least one number "
                    + "and one special symbol (_, . or @).\n" + "Example: hammad_123");
        }
    }

    private void validatePassword(String password)
            throws SQLException {
        if (password == null || password.trim().isEmpty()) {
            throw new SQLException("Password is required.");
        }
        if (password.length() < 8) {
            throw new SQLException("Password must be at least 8 characters long.");
        }
    }

    private String hashPassword(String password)
            throws SQLException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                String value = Integer.toHexString( hash[i] & 0xff);
                if (value.length() == 1) {
                    result.append('0');
                }
                result.append(value);
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new SQLException( "Password security system is unavailable.", e);
        }
    }
        
    private void validateEmail(String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            throw new SQLException("Email is required.");
        }
        if (!email.trim().matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")) {
            throw new SQLException("Enter a valid email address.\nExample: hammad@gmail.com");
        }
    }
}