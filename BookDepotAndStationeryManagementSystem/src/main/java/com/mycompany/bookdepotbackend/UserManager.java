package com.mycompany.bookdepotbackend;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.TimeUnit;

public class UserManager {

    private static int currentUserId = -1;
    private static String currentFullName = "";

    public static int getCurrentUserId() {
        return currentUserId;
    }

    public static String getCurrentFullName() {
        return currentFullName;
    }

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
        String sql = "SELECT user_id, full_name FROM users "
                + "WHERE (username = ? COLLATE NOCASE OR (email <> '' AND email = ? COLLATE NOCASE)) "
                + "AND password_hash = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String id = usernameOrEmail.trim();
            statement.setString(1, id);
            statement.setString(2, id);
            statement.setString(3, hashPassword(password));
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    currentUserId = result.getInt("user_id");
                    String name = result.getString("full_name");
                    currentFullName = name == null ? "" : name.trim();
                    DashboardManager.overdueAlertShown = false;
                    return true;
                }
                return false;
            }
        }
    }

    // =========================================================================
    // SEPARATE OWNER SECURITY PASSWORD & FINGERPRINT BACKEND
    // =========================================================================
    private void ensureOwnerSecurityTable(Connection connection) throws SQLException {
        String createSql = "CREATE TABLE IF NOT EXISTS owner_security ("
                + "id INTEGER PRIMARY KEY CHECK (id = 1), "
                + "password_hash TEXT NOT NULL, "
                + "updated_at TEXT DEFAULT CURRENT_TIMESTAMP)";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createSql);
        }
    }

    public boolean isOwnerPasswordSet() throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            ensureOwnerSecurityTable(connection);
            String sql = "SELECT password_hash FROM owner_security WHERE id = 1";
            try (PreparedStatement stmt = connection.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getString("password_hash") != null
                        && !rs.getString("password_hash").isEmpty();
            }
        }
    }

    public void saveOwnerSecurityPassword(String newPassword) throws SQLException {
        if (newPassword == null || newPassword.trim().length() < 4) {
            throw new SQLException("Owner password must be at least 4 characters long.");
        }
        try (Connection connection = DatabaseManager.getConnection()) {
            ensureOwnerSecurityTable(connection);
            String upsertSql = "INSERT INTO owner_security (id, password_hash, updated_at) "
                    + "VALUES (1, ?, CURRENT_TIMESTAMP) "
                    + "ON CONFLICT(id) DO UPDATE SET password_hash = excluded.password_hash, "
                    + "updated_at = CURRENT_TIMESTAMP";
            try (PreparedStatement stmt = connection.prepareStatement(upsertSql)) {
                stmt.setString(1, hashPassword(newPassword));
                stmt.executeUpdate();
            }
        }
    }

    public boolean verifyOwnerPassword(String password) throws SQLException {
        if (password == null || password.isEmpty()) {
            return false;
        }
        try (Connection connection = DatabaseManager.getConnection()) {
            ensureOwnerSecurityTable(connection);
            String sql = "SELECT password_hash FROM owner_security WHERE id = 1";
            try (PreparedStatement stmt = connection.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String ownerHash = rs.getString("password_hash");
                    return ownerHash != null && ownerHash.equals(hashPassword(password));
                }
                return false;
            }
        }
    }

    public static String verifyWindowsFingerprint() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) {
            return "UNAVAILABLE:Fingerprint is only supported on Windows.";
        }
        String psCommand =
                "Add-Type -AssemblyName System.Runtime.WindowsRuntime; "
                + "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { "
                + "$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and "
                + "$_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]; "
                + "function Await($WinRtTask,$ResultType) { "
                + "$asTask = $asTaskGeneric.MakeGenericMethod($ResultType); "
                + "$netTask =$asTask.Invoke($null, @($WinRtTask)); "
                + "$netTask.Wait(-1) | Out-Null; "
                + "$netTask.Result }; "
                + "$null = [Windows.Security.Credentials.UI.UserConsentVerifier,Windows.Security.Credentials.UI,ContentType=WindowsRuntime]; "
                + "$avail = Await ([Windows.Security.Credentials.UI.UserConsentVerifier]::CheckAvailabilityAsync()) "
                + "([Windows.Security.Credentials.UI.UserConsentVerifierAvailability]); "
                + "if ($avail -ne 'Available') { Write-Output ('UNAVAILABLE:' +$avail); exit 0 }; "
                + "$res = Await ([Windows.Security.Credentials.UI.UserConsentVerifier]::RequestVerificationAsync('Al-Badr Book Depot - Owner Verification')) "
                + "([Windows.Security.Credentials.UI.UserConsentVerificationResult]); "
                + "Write-Output ('RESULT:' + $res);";
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", psCommand);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(45, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "TIMEOUT";
            }
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line.trim());
                }
            }
            return output.toString();
        } catch (Exception e) {
            return "ERROR:" + e.getMessage();
        }
    }

    private void validateFullName(String fullName) throws SQLException {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new SQLException("Full name is required.");
        }
        String cleanName = fullName.trim();
        if (!cleanName.matches("[A-Za-z ]{3,50}")) {
            throw new SQLException("Full name must contain only letters and spaces.");
        }
    }

    private void validateUsername(String username) throws SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new SQLException("Username is required.");
        }
        String cleanUsername = username.trim();
        if (!cleanUsername.equals(cleanUsername.toLowerCase())) {
            throw new SQLException("Username must be written in lowercase letters.");
        }
        if (!cleanUsername.matches("[a-z][a-z0-9_.@]{4,19}")) {
            throw new SQLException("Username must start with a lowercase letter "
                    + "and contain 5 to 20 characters.\n" + "Only lowercase letters, numbers, underscore (_), "
                    + "dot (.) and @ are allowed.\n" + "Example: hammad_123");
        }
        boolean hasNumber = false;
        boolean hasSpecial = false;
        for (int i = 0; i < cleanUsername.length(); i++) {
            char character = cleanUsername.charAt(i);
            if (Character.isDigit(character)) {
                hasNumber = true;
            }
            if (character == '_' || character == '.' || character == '@') {
                hasSpecial = true;
            }
        }
        if (!hasNumber || !hasSpecial) {
            throw new SQLException("Username must contain at least one number "
                    + "and one special symbol (_, . or @).\n" + "Example: hammad_123");
        }
    }

    private void validatePassword(String password) throws SQLException {
        if (password == null || password.trim().isEmpty()) {
            throw new SQLException("Password is required.");
        }
        if (password.length() < 8) {
            throw new SQLException("Password must be at least 8 characters long.");
        }
    }

    private String hashPassword(String password) throws SQLException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                String value = Integer.toHexString(hash[i] & 0xff);
                if (value.length() == 1) {
                    result.append('0');
                }
                result.append(value);
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new SQLException("Password security system is unavailable.", e);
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
    
    public boolean resetPassword(String usernameOrEmail, String newPassword) throws SQLException {
        validatePassword(newPassword);
        String sql = "UPDATE users SET password_hash = ? "
                + "WHERE username = ? COLLATE NOCASE OR (email <> '' AND email = ? COLLATE NOCASE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashPassword(newPassword));
            ps.setString(2, usernameOrEmail.trim());
            ps.setString(3, usernameOrEmail.trim());
            return ps.executeUpdate() > 0;
        }
    }
    
    private void ensurePinTable(java.sql.Connection conn) throws SQLException {
        try (java.sql.Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS security_settings (id INTEGER PRIMARY KEY, owner_pin TEXT NOT NULL)");
            st.execute("INSERT OR IGNORE INTO security_settings (id, owner_pin) VALUES (1, '1234')");
        }
    }

    public String getOwnerPin() throws SQLException {
        try (java.sql.Connection conn = DatabaseManager.getConnection()) {
            ensurePinTable(conn);
            try (java.sql.Statement st = conn.createStatement();
                 java.sql.ResultSet rs = st.executeQuery("SELECT owner_pin FROM security_settings WHERE id = 1")) {
                if (rs.next()) {
                    return rs.getString("owner_pin");
                }
            }
        }
        return "1234";
    }

    public boolean changeOwnerPin(String oldPin, String newPin) throws SQLException {
        if (!getOwnerPin().equals(oldPin.trim())) {
            return false;
        }
        try (java.sql.Connection conn = DatabaseManager.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement("UPDATE security_settings SET owner_pin = ? WHERE id = 1")) {
            ps.setString(1, newPin.trim());
            return ps.executeUpdate() > 0;
        }
    }
}