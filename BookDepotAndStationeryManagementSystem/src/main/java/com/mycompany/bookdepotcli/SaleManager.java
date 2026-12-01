/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotcli;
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
            throw new SQLException( product.getName() + " is out of stock.");
        }
        if (quantity > product.getQuantity()) {
            throw new SQLException( "Only " + product.getQuantity() + " unit(s) of " + product.getName() + " are available in stock.");
        }
        for (int i = 0; i < cartSize; i++) {
            SaleItem item = cart[i];
            if (item.getProduct().getProductId() .equalsIgnoreCase(product.getProductId())) {
                int combinedQuantity = item.getQuantity() + quantity;
                if (combinedQuantity > product.getQuantity()) {
                    throw new SQLException( "Only " + product.getQuantity() + " unit(s) of " + product.getName() + " are available in stock.");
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
            if (cart[i].getProduct().getProductId() .equalsIgnoreCase(productId.trim())) {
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
        return completeSale("", "", getTotal());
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
                if (!cleanCustomer.isEmpty() && !cleanCustomer.matches("[A-Za-z][A-Za-z .]{1,49}")) {
            throw new SQLException("Customer name must contain only letters and spaces.");
        }
        if (!cleanPhone.isEmpty() && !cleanPhone.matches("\\+?[0-9]{10,13}")) {
            throw new SQLException("Valid phone number is required (10 to 13 digits).\nExample: 03001234567");
        }
        if (balanceDue.signum() > 0) {
            if (!cleanCustomer.matches("[A-Za-z][A-Za-z .]{1,49}")) {
                throw new SQLException("Customer name is required (letters and spaces only).");
            }
            if (!cleanPhone.matches("\\+?[0-9]{10,13}")) {
                throw new SQLException("Valid phone number is required (10 to 13 digits).\nExample: 03001234567");
            }
        }
        String updateStockSql ="UPDATE branch_stock "
                + "SET quantity = quantity - ? "
                + "WHERE product_id = ? AND branch_id = ? "
                + "AND quantity >= ?";
        String findCostSql ="SELECT average_cost FROM branch_stock "
                + "WHERE product_id = ? AND branch_id = ?";
        String insertSaleSql = "INSERT INTO sales (branch_id, total_amount, customer_name, customer_phone, "
                + "payment_status, amount_paid, balance_due, discount_amount) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String insertItemSql ="INSERT INTO sale_items "
                + "(sale_id, product_id, product_barcode, "
                + "product_name, quantity, unit_price, "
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
                    try (PreparedStatement statement =connection.prepareStatement(updateStockSql)) {
                        statement.setInt(1, item.getQuantity());
                        statement.setString(2, product.getProductId());
                        statement.setInt(3, MAIN_SHOP_ID);
                        statement.setInt(4, item.getQuantity());
                        if (statement.executeUpdate() == 0) {
                            throw new SQLException( "Stock is no longer available for: "+ product.getName());
                        }
                    }
                    costsAtSale[i] = BigDecimal.ZERO;
                    try (PreparedStatement statement =connection.prepareStatement(findCostSql)) {
                        statement.setString( 1, product.getProductId());
                        statement.setInt(2, MAIN_SHOP_ID);
                        try (ResultSet result = statement.executeQuery()) {
                            if (result.next()) {
                                String cost =result.getString("average_cost");
                                if (cost != null&& !cost.trim().isEmpty()) {
                                    costsAtSale[i] =new BigDecimal(cost);
                                }
                            }
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(insertSaleSql)) {
                    statement.setInt(1, MAIN_SHOP_ID);
                    statement.setString( 2, saleTotal.toPlainString());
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
                    try (PreparedStatement statement =connection.prepareStatement(insertItemSql)) {
                        statement.setInt(1, saleId);
                        statement.setString(
                                2, product.getProductId());
                        statement.setString(
                                3, product.getBarcode());
                        statement.setString(
                                4, product.getName());
                        statement.setInt(5, item.getQuantity());
                        statement.setString(6,product.getUnitPrice().toPlainString());
                        statement.setString(7,item.getLineTotal() .toPlainString());
                        statement.setString(8,costsAtSale[i] .toPlainString());
                        statement.executeUpdate();
                    }
                }
                if (paid.signum() > 0) {
                    DatabaseManager.recordPayment(connection, "CUSTOMER", "S-" + saleId,
                            cleanCustomer.isEmpty() ? "Walk-in" : cleanCustomer, paid, balanceDue);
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
        SaleItem[] largerCart =new SaleItem[cart.length * 2];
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
}