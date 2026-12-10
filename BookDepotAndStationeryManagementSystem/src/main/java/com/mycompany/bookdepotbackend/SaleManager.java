/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SaleManager {
    private static final int MAIN_SHOP_ID = 1;
    private static final int INITIAL_CAPACITY = 8;
    private SaleItem[] cart = new SaleItem[INITIAL_CAPACITY];
    private int cartSize = 0;
    private BigDecimal discount = BigDecimal.ZERO;

    public boolean addToCart(Product product, int quantity)
            throws SQLException {
        if (product == null) {
            throw new SQLException("Product was not found.");
        }
        if (quantity <= 0) {
            throw new SQLException("Quantity must be greater than zero.");
        }
        if (product.getQuantity() <= 0) {
            throw new SQLException(product.getName() + " is out of stock.");
        }
        if (quantity > product.getQuantity()) {
            throw new SQLException("Only " + product.getQuantity() + " unit(s) of " + product.getName() + " are available in stock.");
        }
        for (int i = 0; i < cartSize; i++) {
            SaleItem item = cart[i];
            if (item.getProduct().getProductId().equalsIgnoreCase(product.getProductId())) {
                int combinedQuantity = item.getQuantity() + quantity;
                if (combinedQuantity > product.getQuantity()) {
                    throw new SQLException("Only " + product.getQuantity() + " unit(s) of " + product.getName() + " are available in stock.");
                }
                item.increaseQuantity(quantity);
                return true;
            }
        }
        ensureCartCapacity();
        cart[cartSize] = new SaleItem(product, quantity);
        cartSize++;
        return true;
    }

    public SaleItem[] getCart() {
        SaleItem[] result = new SaleItem[cartSize];
        for (int i = 0; i < cartSize; i++) {
            result[i] = cart[i];
        }
        return result;
    }

    public BigDecimal getSubtotal() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (int i = 0; i < cartSize; i++) {
            subtotal = subtotal.add(cart[i].getLineTotal());
        }
        return subtotal;
    }

    public BigDecimal getTotal() {
        BigDecimal total = getSubtotal().subtract(discount);
        return total.signum() < 0 ? BigDecimal.ZERO : total;
    }

    public void setDiscount(BigDecimal newDiscount) {
        discount = (newDiscount == null || newDiscount.signum() < 0) ? BigDecimal.ZERO : newDiscount;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public boolean isCartEmpty() {
        return cartSize == 0;
    }

    public void clearCart() {
        for (int i = 0; i < cartSize; i++) {
            cart[i] = null;
        }
        cartSize = 0;
    }

    public boolean removeItemByProductId(String productId) {
        if (productId == null || productId.trim().isEmpty()) {
            return false;
        }
        for (int i = 0; i < cartSize; i++) {
            if (cart[i].getProduct().getProductId().equalsIgnoreCase(productId.trim())) {
                for (int j = i; j < cartSize - 1; j++) {
                    cart[j] = cart[j + 1];
                }
                cart[cartSize - 1] = null;
                cartSize--;
                return true;
            }
        }
        return false;
    }

    public int completeSale() throws SQLException {
        return completeSale("Walk in", "", getTotal());
    }

    public int completeSale(String customerName, String customerPhone, BigDecimal amountPaid)
            throws SQLException {
        if (discount.compareTo(getSubtotal()) > 0) {
            throw new SQLException("Discount cannot be more than the subtotal.");
        }
        BigDecimal total = getTotal();
        String cleanCustomer = customerName == null ? "" : customerName.trim();
        String cleanPhone = customerPhone == null ? "" : customerPhone.trim();
        BigDecimal paid = amountPaid == null ? total : amountPaid;
        if (paid.compareTo(BigDecimal.ZERO) < 0) {
            throw new SQLException("Amount paid cannot be negative.");
        }
        if (paid.compareTo(total) > 0) {
            paid = total;
        }
        BigDecimal balanceDue = total.subtract(paid);
        String paymentStatus = balanceDue.signum() == 0 ? "PAID"
                : (paid.signum() == 0 ? "PENDING" : "PARTIAL");

        if (!cleanCustomer.matches("[A-Za-z][A-Za-z .-]{1,49}")) {
            throw new SQLException("Customer name is required (letters and spaces only).");
        }
        if (!cleanPhone.isEmpty() && !cleanPhone.matches("\\+?[0-9]{10,13}")) {
            throw new SQLException("Valid phone number is required (10 to 13 digits).\nExample: 03001234567");
        }
        if (balanceDue.signum() > 0) {
            if (!cleanPhone.matches("\\+?[0-9]{10,13}")) {
                throw new SQLException("Valid phone number is required when balance is due (10 to 13 digits).\nExample: 03001234567");
            }
        }

        String updateStockSql = "UPDATE branch_stock "
                + "SET quantity = quantity - ? "
                + "WHERE product_id = ? AND branch_id = ? "
                + "AND quantity >= ?";
        String findCostSql = "SELECT average_cost FROM branch_stock "
                + "WHERE product_id = ? AND branch_id = ?";
        String insertSaleSql = "INSERT INTO sales (branch_id, total_amount, customer_name, customer_phone, "
                + "payment_status, amount_paid, balance_due, discount_amount) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO sale_items "
                + "(sale_id, product_id, product_barcode, "
                + "product_name, quantity, sale_price, "
                + "line_total, unit_cost_at_sale) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        BigDecimal[] costsAtSale = new BigDecimal[cartSize];
        BigDecimal saleTotal = getTotal();
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                for (int i = 0; i < cartSize; i++) {
                    SaleItem item = cart[i];
                    Product product = item.getProduct();
                    try (PreparedStatement statement = connection.prepareStatement(updateStockSql)) {
                        statement.setInt(1, item.getQuantity());
                        statement.setString(2, product.getProductId());
                        statement.setInt(3, MAIN_SHOP_ID);
                        statement.setInt(4, item.getQuantity());
                        if (statement.executeUpdate() == 0) {
                            throw new SQLException("Stock is no longer available for: " + product.getName());
                        }
                    }
                    costsAtSale[i] = BigDecimal.ZERO;
                    try (PreparedStatement statement = connection.prepareStatement(findCostSql)) {
                        statement.setString(1, product.getProductId());
                        statement.setInt(2, MAIN_SHOP_ID);
                        try (ResultSet result = statement.executeQuery()) {
                            if (result.next()) {
                                String cost = result.getString("average_cost");
                                if (cost != null && !cost.trim().isEmpty()) {
                                    costsAtSale[i] = new BigDecimal(cost);
                                }
                            }
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(insertSaleSql)) {
                    statement.setInt(1, MAIN_SHOP_ID);
                    statement.setString(2, saleTotal.toPlainString());
                    statement.setString(3, cleanCustomer);
                    statement.setString(4, cleanPhone);
                    statement.setString(5, paymentStatus);
                    statement.setString(6, paid.toPlainString());
                    statement.setString(7, balanceDue.toPlainString());
                    statement.setString(8, discount.toPlainString());
                    statement.executeUpdate();
                }
                int saleId;
                try (Statement statement = connection.createStatement();
                     ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                    if (!result.next()) {
                        throw new SQLException("Could not create sale invoice.");
                    }
                    saleId = result.getInt(1);
                }
                for (int i = 0; i < cartSize; i++) {
                    SaleItem item = cart[i];
                    Product product = item.getProduct();
                    try (PreparedStatement statement = connection.prepareStatement(insertItemSql)) {
                        statement.setInt(1, saleId);
                        statement.setString(2, product.getProductId());
                        statement.setString(3, product.getBarcode());
                        statement.setString(4, product.getName());
                        statement.setInt(5, item.getQuantity());
                        statement.setString(6, product.getUnitPrice().toPlainString());
                        statement.setString(7, item.getLineTotal().toPlainString());
                        statement.setString(8, costsAtSale[i].toPlainString());
                        statement.executeUpdate();
                    }
                }
                if (paid.signum() > 0) {
                    DatabaseManager.recordPayment(connection, "CUSTOMER", "S-" + saleId,
                            cleanCustomer, paid, balanceDue);
                }
                connection.commit();
                ProductManager.invalidateCache();
                clearCart();
                return saleId;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private void ensureCartCapacity() {
        if (cartSize < cart.length) {
            return;
        }
        SaleItem[] largerCart = new SaleItem[cart.length * 2];
        for (int i = 0; i < cartSize; i++) {
            largerCart[i] = cart[i];
        }
        cart = largerCart;
    }

    public void payDue(String invoice, BigDecimal amount) throws SQLException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SQLException("Payment amount must be greater than zero.");
        }
        int saleId;
        try {
            saleId = Integer.parseInt(invoice.replace("S-", "").trim());
        } catch (NumberFormatException e) {
            throw new SQLException("Invalid invoice number.");
        }
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement find = connection.prepareStatement(
                     "SELECT amount_paid, balance_due, customer_name FROM sales WHERE sale_id = ? AND CAST(balance_due AS REAL) > 0")) {
            find.setInt(1, saleId);
            try (ResultSet rs = find.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("This sale has no pending balance.");
                }
                BigDecimal paid = new BigDecimal(rs.getString("amount_paid"));
                BigDecimal balance = new BigDecimal(rs.getString("balance_due"));
                if (amount.compareTo(balance) > 0) {
                    throw new SQLException("Amount is more than the balance due (Rs. " + balance + ").");
                }
                BigDecimal newBalance = balance.subtract(amount);
                String status = newBalance.signum() == 0 ? "PAID" : "PARTIAL";
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE sales SET amount_paid = ?, balance_due = ?, payment_status = ? WHERE sale_id = ?")) {
                    update.setString(1, paid.add(amount).toPlainString());
                    update.setString(2, newBalance.toPlainString());
                    update.setString(3, status);
                    update.setInt(4, saleId);
                    update.executeUpdate();
                    DatabaseManager.recordPayment(connection, "CUSTOMER", invoice,
                            rs.getString("customer_name"), amount, newBalance);
                }
            }
        }
    }

    private void ensureReturnsTable(Connection connection) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS sale_returns ("
                + "return_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "sale_id INTEGER NOT NULL, "
                + "product_id TEXT NOT NULL, "
                + "product_name TEXT NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "refund_amount TEXT NOT NULL, "
                + "reason TEXT, "
                + "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        }
    }

    public String[] getSaleHeaderForReturn(int saleId) throws SQLException {
        String sql = "SELECT sale_id, COALESCE(customer_name, ''), COALESCE(customer_phone, ''), "
                + "total_amount, amount_paid, balance_due, discount_amount, payment_status "
                + "FROM sales WHERE sale_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, saleId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new String[]{
                    String.valueOf(rs.getInt("sale_id")),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString("total_amount"),
                    rs.getString("amount_paid"),
                    rs.getString("balance_due"),
                    rs.getString("discount_amount"),
                    rs.getString("payment_status")
                };
            }
        }
    }

    public String[][] getSaleItemsForReturn(int saleId) throws SQLException {
        String[][] items = new String[INITIAL_CAPACITY][];
        int count = 0;

        String sql = "SELECT si.product_id, si.product_name, si.quantity AS sold_qty, si.sale_price, "
                + "COALESCE((SELECT SUM(sr.quantity) FROM sale_returns sr "
                + "WHERE sr.sale_id = si.sale_id AND sr.product_id = si.product_id), 0) AS returned_qty "
                + "FROM sale_items si WHERE si.sale_id = ?";

        try (Connection connection = DatabaseManager.getConnection()) {
            ensureReturnsTable(connection);
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setInt(1, saleId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        if (count == items.length) {
                            String[][] larger = new String[items.length * 2][];
                            for (int i = 0; i < count; i++) {
                                larger[i] = items[i];
                            }
                            items = larger;
                        }
                        int soldQty = rs.getInt("sold_qty");
                        int returnedQty = rs.getInt("returned_qty");
                        int remainingQty = Math.max(0, soldQty - returnedQty);
                        items[count] = new String[]{
                            rs.getString("product_id"),
                            rs.getString("product_name"),
                            String.valueOf(soldQty),
                            String.valueOf(returnedQty),
                            String.valueOf(remainingQty),
                            rs.getString("sale_price")
                        };
                        count++;
                    }
                }
            }
        }

        String[][] result = new String[count][];
        for (int i = 0; i < count; i++) {
            result[i] = items[i];
        }
        return result;
    }

    public BigDecimal processItemReturn(int saleId, String productId, int returnQty, String reason)
            throws SQLException {
        if (saleId <= 0) {
            throw new SQLException("Please enter a valid Invoice Number.");
        }
        if (productId == null || productId.trim().isEmpty()) {
            throw new SQLException("Please select an item to return.");
        }
        if (returnQty <= 0) {
            throw new SQLException("Return quantity must be greater than zero.");
        }

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensureReturnsTable(connection);

                String productName;
                int soldQty;
                BigDecimal salePrice;

                String findItemSql = "SELECT product_name, quantity, sale_price FROM sale_items "
                        + "WHERE sale_id = ? AND product_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(findItemSql)) {
                    stmt.setInt(1, saleId);
                    stmt.setString(2, productId.trim());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Item not found in Invoice #" + saleId + ".");
                        }
                        productName = rs.getString("product_name");
                        soldQty = rs.getInt("quantity");
                        salePrice = new BigDecimal(rs.getString("sale_price"));
                    }
                }

                int alreadyReturned = 0;
                String returnedSql = "SELECT COALESCE(SUM(quantity), 0) FROM sale_returns "
                        + "WHERE sale_id = ? AND product_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(returnedSql)) {
                    stmt.setInt(1, saleId);
                    stmt.setString(2, productId.trim());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            alreadyReturned = rs.getInt(1);
                        }
                    }
                }

                int maxReturnable = soldQty - alreadyReturned;
                if (returnQty > maxReturnable) {
                    throw new SQLException("Only " + maxReturnable + " unit(s) can be returned for " + productName + ".");
                }

                BigDecimal refundValue = salePrice.multiply(BigDecimal.valueOf(returnQty));

                String restoreStockSql = "UPDATE branch_stock SET quantity = quantity + ? "
                        + "WHERE product_id = ? AND branch_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(restoreStockSql)) {
                    stmt.setInt(1, returnQty);
                    stmt.setString(2, productId.trim());
                    stmt.setInt(3, MAIN_SHOP_ID);
                    stmt.executeUpdate();
                }

                String insertReturnSql = "INSERT INTO sale_returns "
                        + "(sale_id, product_id, product_name, quantity, refund_amount, reason) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = connection.prepareStatement(insertReturnSql)) {
                    stmt.setInt(1, saleId);
                    stmt.setString(2, productId.trim());
                    stmt.setString(3, productName);
                    stmt.setInt(4, returnQty);
                    stmt.setString(5, refundValue.toPlainString());
                    stmt.setString(6, reason == null ? "" : reason.trim());
                    stmt.executeUpdate();
                }

                BigDecimal cashRefund = refundValue;
                String saleSql = "SELECT total_amount, amount_paid, balance_due FROM sales WHERE sale_id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(saleSql)) {
                    stmt.setInt(1, saleId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            BigDecimal totalAmount = new BigDecimal(rs.getString("total_amount"));
                            BigDecimal amountPaid = new BigDecimal(rs.getString("amount_paid"));
                            BigDecimal balanceDue = new BigDecimal(rs.getString("balance_due"));

                            BigDecimal newTotal = totalAmount.subtract(refundValue);
                            if (newTotal.signum() < 0) {
                                newTotal = BigDecimal.ZERO;
                            }

                            BigDecimal balanceReduction = balanceDue.min(refundValue);
                            BigDecimal newBalance = balanceDue.subtract(balanceReduction);
                            cashRefund = refundValue.subtract(balanceReduction);

                            BigDecimal newPaid = amountPaid.subtract(cashRefund);
                            if (newPaid.signum() < 0) {
                                newPaid = BigDecimal.ZERO;
                            }

                            String newStatus = newBalance.signum() == 0 ? "PAID"
                                    : (newPaid.signum() == 0 ? "PENDING" : "PARTIAL");

                            String updateSaleSql = "UPDATE sales SET total_amount = ?, amount_paid = ?, "
                                    + "balance_due = ?, payment_status = ? WHERE sale_id = ?";
                            try (PreparedStatement upStmt = connection.prepareStatement(updateSaleSql)) {
                                upStmt.setString(1, newTotal.toPlainString());
                                upStmt.setString(2, newPaid.toPlainString());
                                upStmt.setString(3, newBalance.toPlainString());
                                upStmt.setString(4, newStatus);
                                upStmt.setInt(5, saleId);
                                upStmt.executeUpdate();
                            }
                        }
                    }
                }

                connection.commit();
                ProductManager.invalidateCache();
                return cashRefund;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}