/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DashboardManager {

    public static boolean overdueAlertShown = false;

    private static class TransactionNode {

        private String invoiceNo;
        private String saleDate;
        private String itemCount;
        private String totalAmount;
        private TransactionNode next;

        public TransactionNode(
                String invoiceNo,
                String saleDate,
                String itemCount,
                String totalAmount) {

            this.invoiceNo = invoiceNo;
            this.saleDate = saleDate;
            this.itemCount = itemCount;
            this.totalAmount = totalAmount;
            this.next = null;
        }
    }

    private TransactionNode head;
    private TransactionNode tail;
    private int transactionCount;

    public int getTotalProducts() throws SQLException {
        String sql = "SELECT COUNT(*) FROM products WHERE is_active = 1";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return result.next() ? result.getInt(1) : 0;
        }
    }

    public BigDecimal getTodaySales() throws SQLException {
        String sql = "SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM sales "
                + "WHERE date(sale_date, 'localtime') = date('now', 'localtime')";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return new BigDecimal(result.getString(1));
            }

            return BigDecimal.ZERO;
        }
    }

    public BigDecimal getCurrentMonthProfit() throws SQLException {
        String sql =
                "SELECT COALESCE(SUM("
                + "CAST(si.line_total AS REAL) "
                + "- (CAST(si.unit_cost_at_sale AS REAL) * si.quantity)"
                + "), 0) "
                + "FROM sales s "
                + "INNER JOIN sale_items si ON s.sale_id = si.sale_id "
                + "WHERE strftime('%Y-%m', s.sale_date, 'localtime') "
                + "= strftime('%Y-%m', 'now', 'localtime')";

        String discountSql =
                "SELECT COALESCE(SUM(CAST(discount_amount AS REAL)), 0) "
                + "FROM sales "
                + "WHERE strftime('%Y-%m', sale_date, 'localtime') "
                + "= strftime('%Y-%m', 'now', 'localtime')";

        try (Connection connection = DatabaseManager.getConnection()) {
            BigDecimal profit = BigDecimal.ZERO;

            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    profit = new BigDecimal(result.getString(1));
                }
            }

            try (PreparedStatement discountStmt = connection.prepareStatement(discountSql);
                 ResultSet discountResult = discountStmt.executeQuery()) {
                if (discountResult.next()) {
                    BigDecimal discount = new BigDecimal(discountResult.getString(1));
                    profit = profit.subtract(discount);
                }
            }

            return profit;
        }
    }

    public int getSupplierCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM suppliers";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return result.next() ? result.getInt(1) : 0;
        }
    }

    public Product[] getLowStockProducts() throws SQLException {
        Product[] allProducts = new ProductManager().getAllProducts();
        Product[] lowStockProducts = new Product[allProducts.length];
        int count = 0;

        for (int i = 0; i < allProducts.length; i++) {
            Product product = allProducts[i];

            if (product.getQuantity() <= product.getReorderLevel()) {
                lowStockProducts[count] = product;
                count++;
            }
        }

        Product[] exactProducts = new Product[count];

        for (int i = 0; i < count; i++) {
            exactProducts[i] = lowStockProducts[i];
        }

        return exactProducts;
    }

    public int getOverdueDuesCount() throws SQLException {
        String sql =
                "SELECT COUNT(*) FROM sales s "
                + "WHERE CAST(s.balance_due AS REAL) > 0.009 "
                + "AND date(COALESCE("
                + "(SELECT MAX(p.payment_date) FROM payments p WHERE p.party_type = 'CUSTOMER' AND p.invoice = 'S-' || s.sale_id), "
                + "s.sale_date), 'localtime') <= date('now', 'localtime', '-30 days')";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static class OverdueNode {
        final String[] row;
        OverdueNode next;

        OverdueNode(String[] row) {
            this.row = row;
        }
    }

    public String[][] getOverdueDuesRows() throws SQLException {
        String sql =
                "SELECT s.sale_id, "
                + "COALESCE(NULLIF(TRIM(s.customer_name), ''), 'Walk-in Customer') AS cname, "
                + "TRIM(COALESCE(s.customer_phone, '')) AS cphone, "
                + "date(COALESCE("
                + "(SELECT MAX(p.payment_date) FROM payments p WHERE p.party_type = 'CUSTOMER' AND p.invoice = 'S-' || s.sale_id), "
                + "s.sale_date), 'localtime') AS last_dt, "
                + "CAST(julianday('now', 'localtime') - julianday(COALESCE("
                + "(SELECT MAX(p.payment_date) FROM payments p WHERE p.party_type = 'CUSTOMER' AND p.invoice = 'S-' || s.sale_id), "
                + "s.sale_date), 'localtime') AS INTEGER) AS overdue_days, "
                + "s.balance_due "
                + "FROM sales s "
                + "WHERE CAST(s.balance_due AS REAL) > 0.009 "
                + "AND date(COALESCE("
                + "(SELECT MAX(p.payment_date) FROM payments p WHERE p.party_type = 'CUSTOMER' AND p.invoice = 'S-' || s.sale_id), "
                + "s.sale_date), 'localtime') <= date('now', 'localtime', '-30 days') "
                + "ORDER BY overdue_days DESC, s.sale_id ASC";

        OverdueNode head = null;
        OverdueNode tail = null;
        int count = 0;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String cname = rs.getString("cname");
                String phone = rs.getString("cphone");
                String party = phone.isEmpty() ? cname : (cname + " (" + phone + ")");
                String invoice = "S-" + rs.getInt("sale_id");
                String lastDate = rs.getString("last_dt");
                String days = rs.getInt("overdue_days") + " days";
                String due;
                try {
                    due = "Rs. " + new BigDecimal(rs.getString("balance_due").trim())
                            .setScale(2, RoundingMode.HALF_UP).toPlainString();
                } catch (Exception e) {
                    due = "Rs. " + rs.getString("balance_due");
                }
                OverdueNode node = new OverdueNode(new String[]{party, invoice, lastDate, days, due});
                if (head == null) {
                    head = node;
                    tail = node;
                } else {
                    tail.next = node;
                    tail = node;
                }
                count++;
            }
        }

        String[][] rows = new String[count][5];
        OverdueNode curr = head;
        int idx = 0;
        while (curr != null) {
            rows[idx++] = curr.row;
            curr = curr.next;
        }
        return rows;
    }

    public String[][] getRecentSalesRows() throws SQLException {
        clearTransactionList();

        String sql =
                "SELECT s.sale_id, datetime(s.sale_date, 'localtime') AS sale_date, "
                + "COUNT(si.sale_item_id) AS item_count, "
                + "s.total_amount "
                + "FROM sales s "
                + "LEFT JOIN sale_items si "
                + "ON s.sale_id = si.sale_id "
                + "GROUP BY s.sale_id "
                + "ORDER BY s.sale_id DESC "
                + "LIMIT 50";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                addTransactionAtEnd(
                        "S-" + result.getString("sale_id"),
                        result.getString("sale_date"),
                        result.getString("item_count"),
                        result.getString("total_amount")
                );
            }
        }

        return convertLinkedListToRows();
    }

    private void addTransactionAtEnd(
            String invoiceNo,
            String saleDate,
            String itemCount,
            String totalAmount) {

        TransactionNode newNode = new TransactionNode(
                invoiceNo,
                saleDate,
                itemCount,
                totalAmount
        );

        if (head == null) {
            head = newNode;
            tail = newNode;
        } else {
            tail.next = newNode;
            tail = newNode;
        }

        transactionCount++;
    }

    private String[][] convertLinkedListToRows() {
        String[][] rows = new String[transactionCount][4];

        TransactionNode current = head;
        int index = 0;

        while (current != null) {
            rows[index][0] = current.invoiceNo;
            rows[index][1] = current.saleDate;
            rows[index][2] = current.itemCount;
            rows[index][3] = current.totalAmount;

            current = current.next;
            index++;
        }

        return rows;
    }

    private void clearTransactionList() {
        head = null;
        tail = null;
        transactionCount = 0;
    }
}