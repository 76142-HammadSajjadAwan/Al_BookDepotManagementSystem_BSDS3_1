/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final Path DB_FOLDER = Path.of(System.getProperty("user.home"), "BookDepotData");
    private static final Path DB_FILE = DB_FOLDER.resolve("bookdepot.db");
    private static final String DB_URL = "jdbc:sqlite:" + DB_FILE.toAbsolutePath().toString().replace("\\", "/");
    private static final int MAIN_SHOP_ID = 1;
    private static final int DEFAULT_REORDER_LEVEL = 5;
    private static final String MAIN_SHOP_NAME = "Al-Badr Book Depot (Chinari)";

    private DatabaseManager() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Files.createDirectories(DB_FOLDER);
        } catch (IOException e) {
            throw new SQLException("Could not create the local database folder.", e);
        }
        Connection connection = DriverManager.getConnection(DB_URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }

    public static void initializeDatabase() throws SQLException {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS branches ("
                    + "branch_id INTEGER PRIMARY KEY, "
                    + "branch_name TEXT NOT NULL UNIQUE, "
                    + "is_main INTEGER NOT NULL DEFAULT 1 "
                    + "CHECK (is_main IN (0, 1))"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS suppliers ("
                    + "supplier_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "supplier_name TEXT NOT NULL UNIQUE COLLATE NOCASE"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                    + "user_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "full_name TEXT NOT NULL, "
                    + "username TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + "password_hash TEXT NOT NULL, "
                    + "created_at TEXT NOT NULL "
                    + "DEFAULT CURRENT_TIMESTAMP"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS products ("
                    + "product_id TEXT PRIMARY KEY, "
                    + "barcode TEXT NOT NULL UNIQUE, "
                    + "name TEXT NOT NULL, "
                    + "category TEXT NOT NULL, "
                    + "brand TEXT NOT NULL, "
                    + "unit_price TEXT NOT NULL, "
                    + "is_active INTEGER NOT NULL DEFAULT 1 "
                    + "CHECK (is_active IN (0, 1))"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS branch_stock ("
                    + "product_id TEXT NOT NULL, "
                    + "branch_id INTEGER NOT NULL, "
                    + "quantity INTEGER NOT NULL DEFAULT 0 "
                    + "CHECK (quantity >= 0), "
                    + "reorder_level INTEGER NOT NULL DEFAULT 5 "
                    + "CHECK (reorder_level >= 0), "
                    + "average_cost TEXT NOT NULL DEFAULT '0', "
                    + "PRIMARY KEY (product_id, branch_id), "
                    + "FOREIGN KEY (product_id) "
                    + "REFERENCES products(product_id), "
                    + "FOREIGN KEY (branch_id) "
                    + "REFERENCES branches(branch_id)"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS sales ("
                    + "sale_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "branch_id INTEGER NOT NULL, "
                    + "sale_date TEXT NOT NULL "
                    + "DEFAULT CURRENT_TIMESTAMP, "
                    + "total_amount TEXT NOT NULL, "
                    + "FOREIGN KEY (branch_id) "
                    + "REFERENCES branches(branch_id)"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS sale_items ("
                    + "sale_item_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "sale_id INTEGER NOT NULL, "
                    + "product_id TEXT, "
                    + "product_barcode TEXT NOT NULL, "
                    + "product_name TEXT NOT NULL, "
                    + "quantity INTEGER NOT NULL CHECK (quantity > 0), "
                    + "sale_price TEXT NOT NULL, "
                    + "line_total TEXT NOT NULL, "
                    + "unit_cost_at_sale TEXT NOT NULL DEFAULT '0', "
                    + "FOREIGN KEY (sale_id) "
                    + "REFERENCES sales(sale_id) ON DELETE CASCADE"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS purchases ("
                    + "purchase_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "branch_id INTEGER NOT NULL, "
                    + "purchase_date TEXT NOT NULL "
                    + "DEFAULT CURRENT_TIMESTAMP, "
                    + "supplier_id INTEGER, "
                    + "supplier_name TEXT NOT NULL, "
                    + "invoice_number TEXT, "
                    + "payment_status TEXT NOT NULL DEFAULT 'PAID', "
                    + "amount_paid TEXT NOT NULL DEFAULT '0', "
                    + "balance_due TEXT NOT NULL DEFAULT '0', "
                    + "total_amount TEXT NOT NULL, "
                    + "FOREIGN KEY (branch_id) "
                    + "REFERENCES branches(branch_id), "
                    + "FOREIGN KEY (supplier_id) "
                    + "REFERENCES suppliers(supplier_id)"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS purchase_items ("
                    + "purchase_item_id INTEGER "
                    + "PRIMARY KEY AUTOINCREMENT, "
                    + "purchase_id INTEGER NOT NULL, "
                    + "product_id TEXT, "
                    + "product_barcode TEXT NOT NULL, "
                    + "product_name TEXT NOT NULL, "
                    + "quantity INTEGER NOT NULL CHECK (quantity > 0), "
                    + "unit_cost TEXT NOT NULL, "
                    + "line_total TEXT NOT NULL, "
                    + "FOREIGN KEY (purchase_id) "
                    + "REFERENCES purchases(purchase_id) "
                    + "ON DELETE CASCADE"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS stock_adjustments ("
                    + "adjustment_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "branch_id INTEGER NOT NULL, "
                    + "product_id TEXT NOT NULL, "
                    + "action_type TEXT NOT NULL, "
                    + "quantity_change INTEGER NOT NULL, "
                    + "supplier_name TEXT, "
                    + "notes TEXT, "
                    + "adjustment_date TEXT NOT NULL "
                    + "DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (branch_id) "
                    + "REFERENCES branches(branch_id), "
                    + "FOREIGN KEY (product_id) "
                    + "REFERENCES products(product_id)"
                    + ")");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS payments ("
                    + "payment_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "party_type TEXT NOT NULL, "
                    + "invoice TEXT NOT NULL, "
                    + "party_name TEXT NOT NULL DEFAULT '', "
                    + "amount TEXT NOT NULL, "
                    + "balance_after TEXT NOT NULL DEFAULT '0', "
                    + "payment_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    + ")");
        }
        ensureColumn("branch_stock", "reorder_level", "INTEGER NOT NULL DEFAULT 5");
        ensureColumn("branch_stock", "average_cost", "TEXT NOT NULL DEFAULT '0'");
        ensureColumn("products", "is_active", "INTEGER NOT NULL DEFAULT 1");
        ensureColumn("purchases", "supplier_id", "INTEGER");
        ensureColumn("purchases", "invoice_number", "TEXT");
        ensureColumn("purchases", "payment_status", "TEXT NOT NULL DEFAULT 'PAID'");
        ensureColumn("purchases", "amount_paid", "TEXT NOT NULL DEFAULT '0'");
        ensureColumn("purchases", "balance_due", "TEXT NOT NULL DEFAULT '0'");
        ensureColumn("sale_items", "unit_cost_at_sale", "TEXT NOT NULL DEFAULT '0'");
        if (columnExists("sale_items", "unit_price") && !columnExists("sale_items", "sale_price")) {
            try (Connection connection = getConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE sale_items RENAME COLUMN unit_price TO sale_price");
            }
        }
        ensureColumn("sales", "customer_name", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("sales", "payment_status", "TEXT NOT NULL DEFAULT 'PAID'");
        ensureColumn("sales", "amount_paid", "TEXT NOT NULL DEFAULT '0'");
        ensureColumn("sales", "balance_due", "TEXT NOT NULL DEFAULT '0'");
        ensureColumn("sales", "customer_phone", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("sales", "customer_address", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "email", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("sales", "discount_amount", "TEXT NOT NULL DEFAULT '0'");
        createMainShopRecord();
        migrateExistingSuppliers();
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_purchases_supplier_id " + "ON purchases(supplier_id)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS " + "idx_stock_adjustments_product_id " + "ON stock_adjustments(product_id)");
        }
    }

    private static void createMainShopRecord() throws SQLException {
        String insertSql = "INSERT OR IGNORE INTO branches " + "(branch_id, branch_name, is_main) VALUES (?, ?, 1)";
        String updateSql = "UPDATE branches SET branch_name = ?, is_main = 1 " + "WHERE branch_id = ?";
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                statement.setInt(1, MAIN_SHOP_ID);
                statement.setString(2, MAIN_SHOP_NAME);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                statement.setString(1, MAIN_SHOP_NAME);
                statement.setInt(2, MAIN_SHOP_ID);
                statement.executeUpdate();
            }
        }
    }

    private static void ensureColumn(
            String tableName,
            String columnName,
            String columnDefinition) throws SQLException {
        if (columnExists(tableName, columnName)) {
            return;
        }
        String sql = "ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition;
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private static boolean columnExists(
            String tableName,
            String columnName) throws SQLException {
        String sql = "PRAGMA table_info(" + tableName + ")";
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                if (columnName.equalsIgnoreCase(result.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void migrateExistingSuppliers()
            throws SQLException {
        String addSuppliersSql =
                "INSERT OR IGNORE INTO suppliers (supplier_name) "
                + "SELECT DISTINCT TRIM(supplier_name) "
                + "FROM purchases "
                + "WHERE supplier_name IS NOT NULL "
                + "AND TRIM(supplier_name) <> ''";
        String linkPurchasesSql =
                "UPDATE purchases "
                + "SET supplier_id = ("
                + "SELECT supplier_id FROM suppliers "
                + "WHERE suppliers.supplier_name = "
                + "TRIM(purchases.supplier_name) COLLATE NOCASE"
                + ") WHERE supplier_id IS NULL";
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(addSuppliersSql);
            statement.executeUpdate(linkPurchasesSql);
        }
    }

    public static void recordPayment(Connection connection, String partyType, String invoice,
            String partyName, java.math.BigDecimal amount, java.math.BigDecimal balanceAfter) throws SQLException {
        String sql = "INSERT INTO payments (party_type, invoice, party_name, amount, balance_after) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, partyType);
            statement.setString(2, invoice);
            statement.setString(3, partyName == null ? "" : partyName);
            statement.setString(4, amount.toPlainString());
            statement.setString(5, balanceAfter.toPlainString());
            statement.executeUpdate();
        }
    }

    public static int getOrCreateSupplierId(
            Connection connection, String supplierName) throws SQLException {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new SQLException("Supplier name is required.");
        }
        String cleanName = supplierName.trim();
        String insertSql = "INSERT OR IGNORE INTO suppliers (supplier_name) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
            statement.setString(1, cleanName);
            statement.executeUpdate();
        }
        String selectSql = "SELECT supplier_id FROM suppliers " + "WHERE supplier_name = ? COLLATE NOCASE";
        try (PreparedStatement statement = connection.prepareStatement(selectSql)) {
            statement.setString(1, cleanName);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("supplier_id");
                }
            }
        }
        throw new SQLException("Could not save or find the supplier.");
    }

    public static int getDefaultReorderLevel() {
        return DEFAULT_REORDER_LEVEL;
    }
}