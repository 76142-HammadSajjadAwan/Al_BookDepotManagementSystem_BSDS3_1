/*
- Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
- Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotcli;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DashboardManager {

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

    /*
- Custom Linked List pointers.
     */
    private TransactionNode head;
    private TransactionNode tail;
    private int transactionCount;

    public int getTotalProducts() throws SQLException {
        String sql = "SELECT COUNT(*) FROM products "
                + "WHERE is_active = 1";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return result.next() ? result.getInt(1) : 0;
        }
    }

    public BigDecimal getTodaySales() throws SQLException {
        String sql = "SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM sales "
                + "WHERE date(sale_date, 'localtime') "
                + "= date('now', 'localtime')";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return new BigDecimal(result.getString(1));
            }

            return BigDecimal.ZERO;
        }
    }

    /*
- Current month's profit:
- Selling amount - product cost at sale time - monthly discounts.
     */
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

    /*
- Recent transactions database se read hoti hain,
- phir custom linked list mein add hoti hain.
     */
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

    /*
- Linked List INSERT AT END operation.
     */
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

    /*
- Linked List TRAVERSAL operation.
     */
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

    /*
- Linked List clear operation.
     */
    private void clearTransactionList() {
        head = null;
        tail = null;
        transactionCount = 0;
    }
}