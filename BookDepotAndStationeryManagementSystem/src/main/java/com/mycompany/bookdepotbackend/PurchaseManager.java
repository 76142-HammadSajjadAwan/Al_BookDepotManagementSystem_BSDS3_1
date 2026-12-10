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
import java.sql.Statement;

public class PurchaseManager {
    private static final int MAIN_SHOP_ID = 1;
    private static final int INITIAL_CAPACITY = 16;
    private PurchaseItem[] cart = new PurchaseItem[INITIAL_CAPACITY];
    private int cartSize = 0;

    public boolean addToCart(Product product, int quantity, BigDecimal unitCost)
            throws SQLException {
        if (product == null) {
            throw new SQLException("Product was not found.");
        }
        if (quantity <= 0) {
            throw new SQLException("Quantity must be greater than zero.");
        }
        if (unitCost == null || unitCost.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SQLException("Unit Cost must be greater than zero.");
        }
        if (unitCost.scale() > 2) {
            throw new SQLException("Unit Cost can contain only two decimal places.");
        }

        // Agar wahi product is invoice ke cart mein pehle se hai to quantity aur average unit cost merge karein
        for (int i = 0; i < cartSize; i++) {
            PurchaseItem existing = cart[i];
            if (existing.getProduct().getProductId().equalsIgnoreCase(product.getProductId())) {
                int combinedQty = existing.getQuantity() + quantity;
                BigDecimal combinedCostTotal = existing.getSubtotal()
                        .add(unitCost.multiply(BigDecimal.valueOf(quantity)));
                BigDecimal mergedUnitCost = combinedCostTotal
                        .divide(BigDecimal.valueOf(combinedQty), 2, RoundingMode.HALF_UP);
                cart[i] = new PurchaseItem(product, combinedQty, mergedUnitCost);
                return true;
            }
        }

        ensureCartCapacity();
        cart[cartSize] = new PurchaseItem(product, quantity, unitCost);
        cartSize++;
        return true;
    }

    public PurchaseItem[] getCart() {
        PurchaseItem[] result = new PurchaseItem[cartSize];
        for (int i = 0; i < cartSize; i++) {
            result[i] = cart[i];
        }
        return result;
    }

    public int getDistinctItemCount() {
        return cartSize;
    }

    public boolean isCartEmpty() {
        return cartSize == 0;
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < cartSize; i++) {
            total = total.add(cart[i].getSubtotal());
        }
        return total;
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

    public int completePurchase(String supplierName)
            throws SQLException {
        return completePurchase(supplierName, "MANUAL", "Paid", getTotal());
    }

    public int completePurchase(String supplierName, String invoiceNumber, String paymentStatus, BigDecimal enteredAmountPaid)
            throws SQLException {
        if (cartSize == 0) {
            throw new SQLException("The purchase list is empty.");
        }
        validateSupplierName(supplierName);
        String cleanInvoice = invoiceNumber == null ? "" : invoiceNumber.trim();
        validateInvoiceNumber(cleanInvoice);
        ensureInvoiceIsUnique(supplierName, cleanInvoice);
        String savedPaymentStatus = normalizePaymentStatus(paymentStatus);
        BigDecimal total = getTotal();
        BigDecimal amountPaid = calculateAmountPaid(total, savedPaymentStatus, enteredAmountPaid);
        BigDecimal balanceDue = total.subtract(amountPaid);
        String insertPurchaseSql = "INSERT INTO purchases "
                + "(branch_id, supplier_id, supplier_name, "
                + "invoice_number, payment_status, amount_paid, "
                + "balance_due, total_amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String findStockSql = "SELECT quantity, average_cost FROM branch_stock "
                + "WHERE product_id = ? AND branch_id = ?";
        String updateStockSql = "UPDATE branch_stock "
                + "SET quantity = ?, average_cost = ? "
                + "WHERE product_id = ? AND branch_id = ?";
        String insertStockSql = "INSERT INTO branch_stock "
                + "(product_id, branch_id, quantity, average_cost) "
                + "VALUES (?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO purchase_items "
                + "(purchase_id, product_id, product_barcode, "
                + "product_name, quantity, unit_cost, line_total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int supplierId = DatabaseManager.getOrCreateSupplierId(connection, supplierName.trim());
                try (PreparedStatement statement = connection.prepareStatement(insertPurchaseSql)) {
                    statement.setInt(1, MAIN_SHOP_ID);
                    statement.setInt(2, supplierId);
                    statement.setString(3, supplierName.trim());
                    statement.setString(4, cleanInvoice);
                    statement.setString(5, savedPaymentStatus);
                    statement.setString(6, amountPaid.toPlainString());
                    statement.setString(7, balanceDue.toPlainString());
                    statement.setString(8, total.toPlainString());
                    statement.executeUpdate();
                }
                int purchaseId;
                try (Statement statement = connection.createStatement();
                     ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                    if (!result.next()) {
                        throw new SQLException("Could not create purchase voucher.");
                    }
                    purchaseId = result.getInt(1);
                }
                for (int i = 0; i < cartSize; i++) {
                    PurchaseItem item = cart[i];
                    Product product = item.getProduct();
                    String productId = product.getProductId();
                    int oldQuantity = 0;
                    BigDecimal oldAverageCost = BigDecimal.ZERO;
                    boolean stockRecordExists = false;
                    try (PreparedStatement statement = connection.prepareStatement(findStockSql)) {
                        statement.setString(1, productId);
                        statement.setInt(2, MAIN_SHOP_ID);
                        try (ResultSet result = statement.executeQuery()) {
                            if (result.next()) {
                                stockRecordExists = true;
                                oldQuantity = result.getInt("quantity");
                                String savedCost = result.getString("average_cost");
                                if (savedCost != null && !savedCost.trim().isEmpty()) {
                                    oldAverageCost = new BigDecimal(savedCost);
                                }
                            }
                        }
                    }
                    BigDecimal newAverageCost = calculateAverageCost(oldQuantity, oldAverageCost, item.getQuantity(), item.getUnitCost());
                    int newQuantity = oldQuantity + item.getQuantity();
                    if (stockRecordExists) {
                        try (PreparedStatement statement = connection.prepareStatement(updateStockSql)) {
                            statement.setInt(1, newQuantity);
                            statement.setString(2, newAverageCost.toPlainString());
                            statement.setString(3, productId);
                            statement.setInt(4, MAIN_SHOP_ID);
                            statement.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement statement = connection.prepareStatement(insertStockSql)) {
                            statement.setString(1, productId);
                            statement.setInt(2, MAIN_SHOP_ID);
                            statement.setInt(3, item.getQuantity());
                            statement.setString(4, item.getUnitCost().toPlainString());
                            statement.executeUpdate();
                        }
                    }
                    try (PreparedStatement statement = connection.prepareStatement(insertItemSql)) {
                        statement.setInt(1, purchaseId);
                        statement.setString(2, productId);
                        statement.setString(3, product.getBarcode());
                        statement.setString(4, product.getName());
                        statement.setInt(5, item.getQuantity());
                        statement.setString(6, item.getUnitCost().toPlainString());
                        statement.setString(7, item.getSubtotal().toPlainString());
                        statement.executeUpdate();
                    }
                }
                if (amountPaid.signum() > 0) {
                    DatabaseManager.recordPayment(connection, "SUPPLIER",
                            cleanInvoice.isEmpty() ? "P-" + purchaseId : cleanInvoice,
                            supplierName.trim(), amountPaid, balanceDue);
                }
                connection.commit();
                ProductManager.invalidateCache();
                clearCart();
                return purchaseId;
            } catch (SQLException | NumberFormatException e) {
                connection.rollback();
                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }
                throw new SQLException("Invalid cost value found in database.", e);
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void validateInvoiceHeader(String supplierName, String invoiceNumber) throws SQLException {
        validateSupplierName(supplierName);
        String cleanInvoice = invoiceNumber == null ? "" : invoiceNumber.trim();
        validateInvoiceNumber(cleanInvoice);
        ensureInvoiceIsUnique(supplierName, cleanInvoice);
    }

    private void validateSupplierName(String supplierName)
            throws SQLException {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new SQLException("Supplier Name is required.");
        }
        String cleanName = supplierName.trim();
        if (!cleanName.matches("[A-Za-z0-9&'(). -]{2,60}")) {
            throw new SQLException("Supplier Name must contain 2 to 60 valid characters.\n" + "Example: Dollar Stationers");
        }
        boolean hasLetter = false;
        for (int i = 0; i < cleanName.length(); i++) {
            if (Character.isLetter(cleanName.charAt(i))) {
                hasLetter = true;
                break;
            }
        }
        if (!hasLetter) {
            throw new SQLException("Supplier Name must contain at least one letter.");
        }
    }

    private void validateInvoiceNumber(String invoiceNumber)
            throws SQLException {
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            throw new SQLException("Invoice Number is required.");
        }
        if (!invoiceNumber.matches("[A-Za-z0-9/-]{3,30}")) {
            throw new SQLException("Invoice Number must contain 3 to 30 letters, " + "numbers, hyphens or slashes.\n" + "Example: INV-001");
        }
    }

    private String normalizePaymentStatus(String paymentStatus)
            throws SQLException {
        if (paymentStatus == null) {
            throw new SQLException("Payment Status is required.");
        }
        String status = paymentStatus.trim();
        if (status.equalsIgnoreCase("Paid")) {
            return "PAID";
        }
        if (status.equalsIgnoreCase("Partial")) {
            return "PARTIAL";
        }
        if (status.equalsIgnoreCase("Pending/Credit")) {
            return "PENDING";
        }
        throw new SQLException("Invalid Payment Status.");
    }

    private BigDecimal calculateAmountPaid(BigDecimal total, String paymentStatus, BigDecimal enteredAmountPaid) throws SQLException {
        BigDecimal entered = enteredAmountPaid == null ? BigDecimal.ZERO : enteredAmountPaid;
        if (entered.compareTo(BigDecimal.ZERO) < 0) {
            throw new SQLException("Amount Paid cannot be negative.");
        }
        if (paymentStatus.equals("PAID")) {
            return total;
        }
        if (paymentStatus.equals("PENDING")) {
            return BigDecimal.ZERO;
        }
        if (entered.compareTo(BigDecimal.ZERO) <= 0 || entered.compareTo(total) >= 0) {
            throw new SQLException("For Partial payment, Amount Paid must be " + "greater than zero and less than total.");
        }
        return entered;
    }

    private BigDecimal calculateAverageCost(int oldQuantity, BigDecimal oldAverageCost, int receivedQuantity, BigDecimal incomingUnitCost) {
        if (oldQuantity <= 0 || oldAverageCost == null || oldAverageCost.compareTo(BigDecimal.ZERO) <= 0) {
            return incomingUnitCost.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal oldStockValue = oldAverageCost.multiply(BigDecimal.valueOf(oldQuantity));
        BigDecimal receivedStockValue = incomingUnitCost.multiply(BigDecimal.valueOf(receivedQuantity));
        int newQuantity = oldQuantity + receivedQuantity;
        return oldStockValue.add(receivedStockValue).divide(BigDecimal.valueOf(newQuantity), 4, RoundingMode.HALF_UP);
    }

    private void ensureCartCapacity() {
        if (cartSize < cart.length) {
            return;
        }
        PurchaseItem[] largerCart = new PurchaseItem[cart.length * 2];
        for (int i = 0; i < cartSize; i++) {
            largerCart[i] = cart[i];
        }
        cart = largerCart;
    }

    public void payDue(String invoice, String supplier, BigDecimal amount) throws SQLException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SQLException("Payment amount must be greater than zero.");
        }
        String findSql = "SELECT purchase_id, amount_paid, balance_due FROM purchases "
                + "WHERE COALESCE(NULLIF(invoice_number, ''), 'P-' || purchase_id) = ? "
                + "AND COALESCE(NULLIF(supplier_name, ''), 'Supplier') = ? "
                + "AND CAST(balance_due AS REAL) > 0 ORDER BY purchase_id LIMIT 1";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement find = connection.prepareStatement(findSql)) {
            find.setString(1, invoice);
            find.setString(2, supplier);
            try (ResultSet rs = find.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("This purchase has no pending balance.");
                }
                int purchaseId = rs.getInt("purchase_id");
                BigDecimal paid = new BigDecimal(rs.getString("amount_paid"));
                BigDecimal balance = new BigDecimal(rs.getString("balance_due"));
                if (amount.compareTo(balance) > 0) {
                    throw new SQLException("Amount is more than the balance due (Rs. " + balance + ").");
                }
                BigDecimal newPaid = paid.add(amount);
                BigDecimal newBalance = balance.subtract(amount);
                String status = newBalance.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL";
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE purchases SET amount_paid = ?, balance_due = ?, payment_status = ? WHERE purchase_id = ?")) {
                    update.setString(1, newPaid.toPlainString());
                    update.setString(2, newBalance.toPlainString());
                    update.setString(3, status);
                    update.setInt(4, purchaseId);
                    update.executeUpdate();
                    DatabaseManager.recordPayment(connection, "SUPPLIER", invoice, supplier, amount, newBalance);
                }
            }
        }
    }

    private void ensureInvoiceIsUnique(String supplierName, String invoice) throws SQLException {
        if (invoice.isEmpty() || invoice.equalsIgnoreCase("MANUAL")) {
            return;
        }
        String sql = "SELECT 1 FROM purchases WHERE invoice_number = ? COLLATE NOCASE "
                + "AND supplier_name = ? COLLATE NOCASE LIMIT 1";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, invoice);
            statement.setString(2, supplierName.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    throw new SQLException("This invoice number is already saved for this supplier.");
                }
            }
        }
    }
}