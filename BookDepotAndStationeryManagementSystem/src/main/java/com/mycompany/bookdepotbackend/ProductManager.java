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
public class ProductManager {
    private static final int MAIN_SHOP_ID = 1;
    // =========================================================================
    // 1. CUSTOM HASH TABLE (Separate Chaining for O(1) Barcode & ID Lookup)
    // =========================================================================
    private static class HashNode { String key; Product product; HashNode next;
        HashNode(String key, Product product) {
            this.key = key;
            this.product = product;
            this.next = null;
        }
    }
    private static final int HASH_TABLE_CAPACITY = 101;
    private final HashNode[] barcodeBuckets = new HashNode[HASH_TABLE_CAPACITY];
    private final HashNode[] idBuckets = new HashNode[HASH_TABLE_CAPACITY];
    private static int dataVersion = 0;
    private int loadedVersion = -1;
    public static void invalidateCache() {
        dataVersion++;
    }
    private void ensureLoaded() throws SQLException {
        if (loadedVersion != dataVersion) {
            refreshStructuresFromDatabase();
        }
    }
    
    private int computeHash(String key) {
        String cleanKey = key.trim().toLowerCase();
        int hash = 0;
        for (int i = 0; i < cleanKey.length(); i++) {
            hash = 31 * hash + cleanKey.charAt(i);
        }
        return Math.floorMod(hash, HASH_TABLE_CAPACITY);
    }

    private void putInHashTable(HashNode[] table, String key, Product product) {
        if (key == null || key.trim().isEmpty()) {
            return;
        }
        String normalizedKey = key.trim().toLowerCase();
        int index = computeHash(normalizedKey);
        HashNode current = table[index];
        while (current != null) {
            if (current.key.equals(normalizedKey)) {
                current.product = product;
                return;
            }
            current = current.next;
        }
        HashNode newNode = new HashNode(normalizedKey, product);
        newNode.next = table[index];
        table[index] = newNode;
    }

    private Product getFromHashTable(HashNode[] table, String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String normalizedKey = key.trim().toLowerCase();
        int index = computeHash(normalizedKey);
        HashNode current = table[index];
        while (current != null) {
            if (current.key.equals(normalizedKey)) {
                return current.product;
            }
            current = current.next;
        }
        return null;
    }

    private void clearHashTables() {
        for (int i = 0; i < HASH_TABLE_CAPACITY; i++) {
            barcodeBuckets[i] = null;
            idBuckets[i] = null;
        }
    }

    // =========================================================================
    // 2. CUSTOM BINARY SEARCH TREE (BST ordered by Product Name)
    // =========================================================================
    private static class BSTNode {
        Product product;
        BSTNode left;
        BSTNode right;
        BSTNode(Product product) {
            this.product = product;
        }
    }
    private BSTNode bstRoot = null;
    private int bstSize = 0;
    private void insertIntoBST(Product product) {
        bstRoot = insertBSTRecursive(bstRoot, product);
    }

    private BSTNode insertBSTRecursive(BSTNode root, Product product) {
        if (root == null) {
            bstSize++;
            return new BSTNode(product);
        }
        int cmp = product.getName().compareToIgnoreCase(root.product.getName());
        if (cmp < 0) {
            root.left = insertBSTRecursive(root.left, product);
        } else if (cmp > 0) {
            root.right = insertBSTRecursive(root.right, product);
        } else {
            int idCmp = product.getProductId().compareToIgnoreCase(root.product.getProductId());
            if (idCmp < 0) {
                root.left = insertBSTRecursive(root.left, product);
            } else {
                root.right = insertBSTRecursive(root.right, product);
            }
        }
        return root;
    }

    public Product[] getAllProductsSortedByName() throws SQLException {
        ensureLoaded();
        Product[] sorted = new Product[bstSize];
        int[] index = {0};
        inOrderTraversal(bstRoot, sorted, index);
        return sorted;
    }

    private void inOrderTraversal(BSTNode node, Product[] result, int[] index) {
        if (node == null) {
            return;
        }
        inOrderTraversal(node.left, result, index);
        result[index[0]++] = node.product;
        inOrderTraversal(node.right, result, index);
    }

    public Product searchExactNameInBST(String name) throws SQLException {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        ensureLoaded();
        BSTNode current = bstRoot;
        String target = name.trim();

        while (current != null) {
            int cmp = target.compareToIgnoreCase(current.product.getName());
            if (cmp == 0) {
                return current.product;
            } else if (cmp < 0) {
                current = current.left;
            } else {
                current = current.right;
            }
        }
        return null;
    }

    // =========================================================================
    // DATABASE SYNC & PRODUCT OPERATIONS
    // =========================================================================
    private void refreshStructuresFromDatabase() throws SQLException {
        clearHashTables();
        bstRoot = null;
        bstSize = 0;
        Product[] dbProducts = fetchActiveProductsFromDB();
        for (int i = 0; i < dbProducts.length; i++) {
            Product p = dbProducts[i];
            putInHashTable(barcodeBuckets, p.getBarcode(), p);
            putInHashTable(idBuckets, p.getProductId(), p);
            insertIntoBST(p);
        }
        loadedVersion = dataVersion;
    }

    private Product[] fetchActiveProductsFromDB() throws SQLException {
        String countSql = "SELECT COUNT(*) FROM products WHERE is_active = 1";
        String selectSql ="SELECT p.product_id, p.barcode, p.name, p.category, p.brand, "
                + "p.unit_price, p.is_active, "
                + "COALESCE(bs.quantity, 0) AS quantity, "
                + "COALESCE(bs.reorder_level, 5) AS reorder_level, "
                + "COALESCE(bs.average_cost, '0.00') AS average_cost "
                + "FROM products p "
                + "LEFT JOIN branch_stock bs "
                + "ON p.product_id = bs.product_id AND bs.branch_id = ? "
                + "WHERE p.is_active = 1";
        try (Connection connection = DatabaseManager.getConnection()) {
            int total = 0;
            try (PreparedStatement countStmt = connection.prepareStatement(countSql);
                ResultSet countRs = countStmt.executeQuery()) {
                if (countRs.next()) {
                    total = countRs.getInt(1);
                }
            }
            Product[] products = new Product[total];
            int idx = 0;
            try (PreparedStatement stmt = connection.prepareStatement(selectSql)) {
                stmt.setInt(1, MAIN_SHOP_ID);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next() && idx < total) {
                        products[idx++] = mapRowToProduct(rs);
                    }
                }
            }
            return products;
        }
    }

    public Product[] getAllProducts() throws SQLException {
        return getAllProductsSortedByName();
    }

    public Product findByBarcode(String barcode) throws SQLException {
        if (barcode == null || barcode.trim().isEmpty()) {
            return null;
        }
        ensureLoaded();
        return getFromHashTable(barcodeBuckets, barcode);
    }

    public Product findByProductId(String productId) throws SQLException {
        if (productId == null || productId.trim().isEmpty()) {
            return null;
        }
        ensureLoaded();
        return getFromHashTable(idBuckets, productId);
    }
    
    public Product[] findByName(String name) throws SQLException {
        if (name == null || name.trim().isEmpty()) {
            return getAllProductsSortedByName();
        }
        ensureLoaded();
        String keyword = name.trim().toLowerCase();
        Product[] temp = new Product[bstSize];
        int[] matchCount = {0};
        collectByNameOnlyFromBST(bstRoot, keyword, temp, matchCount);

        Product[] results = new Product[matchCount[0]];
        for (int i = 0; i < matchCount[0]; i++) {
            results[i] = temp[i];
        }
        return results;
    }

    private void collectByNameOnlyFromBST(
            BSTNode node, String keyword, Product[] buffer, int[] count) {
        if (node == null) {
            return;
        }
        collectByNameOnlyFromBST(node.left, keyword, buffer, count);
        Product p = node.product;
        if (p.getName() != null && p.getName().toLowerCase().contains(keyword)) {
            buffer[count[0]++] = p;
        }
        collectByNameOnlyFromBST(node.right, keyword, buffer, count);
    }

    public Product[] searchProducts(String query) throws SQLException {
        if (query == null || query.trim().isEmpty()) {
            return getAllProductsSortedByName();
        }

        ensureLoaded();
        Product exactByBarcode = getFromHashTable(barcodeBuckets, query);
        if (exactByBarcode != null) {
            return new Product[]{exactByBarcode};
        }

        Product exactById = getFromHashTable(idBuckets, query);
        if (exactById != null) {
            return new Product[]{exactById};
        }
        String keyword = query.trim().toLowerCase();
        Product[] temp = new Product[bstSize];
        int[] matchCount = {0};
        collectMatchingProductsFromBST(bstRoot, keyword, temp, matchCount);

        Product[] results = new Product[matchCount[0]];
        for (int i = 0; i < matchCount[0]; i++) {
            results[i] = temp[i];
        }
        return results;
    }

    private void collectMatchingProductsFromBST(
            BSTNode node, String keyword, Product[] buffer, int[] count) {
        if (node == null) {
            return;
        }
        collectMatchingProductsFromBST(node.left, keyword, buffer, count);

        Product p = node.product;
        boolean matches =
                (p.getName() != null && p.getName().toLowerCase().contains(keyword))
                || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(keyword))
                || (p.getProductId() != null && p.getProductId().toLowerCase().contains(keyword))
                || (p.getCategory() != null && p.getCategory().toLowerCase().contains(keyword))
                || (p.getBrand() != null && p.getBrand().toLowerCase().contains(keyword));

        if (matches) {
            buffer[count[0]++] = p;
        }

        collectMatchingProductsFromBST(node.right, keyword, buffer, count);
    }

    public boolean addNewProduct(
            String barcode,
            String name,
            String category,
            String brand,
            int openingStock,
            BigDecimal openingCost,
            BigDecimal unitPrice,
            int reorderLevel) throws SQLException {

        validateProductInputs(barcode, name, category, brand,
                openingStock, openingCost, unitPrice, reorderLevel);

        if (findByBarcode(barcode.trim()) != null) {
            throw new SQLException("A product with this barcode already exists.");
        }

        String nextProductId = generateNextProductId();

        String insertProductSql =
                "INSERT INTO products "
                + "(product_id, barcode, name, category, brand, "
                + "unit_price, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, 1)";

        String insertStockSql =
                "INSERT INTO branch_stock "
                + "(branch_id, product_id, quantity, reorder_level, average_cost) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = connection.prepareStatement(insertProductSql)) {
                    stmt.setString(1, nextProductId);
                    stmt.setString(2, barcode.trim());
                    stmt.setString(3, name.trim());
                    stmt.setString(4, category.trim());
                    stmt.setString(5, brand == null ? "" : brand.trim());
                    stmt.setString(6, unitPrice.toPlainString());
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(insertStockSql)) {
                    stmt.setInt(1, MAIN_SHOP_ID);
                    stmt.setString(2, nextProductId);
                    stmt.setInt(3, openingStock);
                    stmt.setInt(4, reorderLevel);
                    stmt.setString(5, openingCost.toPlainString());
                    stmt.executeUpdate();
                }

                connection.commit();
                invalidateCache();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean updateProduct(
            String productId,
            String barcode,
            String name,
            String category,
            String brand,
            int stock,
            BigDecimal cost,
            BigDecimal unitPrice,
            int reorderLevel) throws SQLException {

        if (productId == null || productId.trim().isEmpty()) {
            throw new SQLException("Product ID is required for update.");
        }

        validateProductInputs(barcode, name, category, brand,
                stock, cost, unitPrice, reorderLevel);

        Product existingWithBarcode = findByBarcode(barcode.trim());
        if (existingWithBarcode != null
                && !existingWithBarcode.getProductId().equalsIgnoreCase(productId.trim())) {
            throw new SQLException("Another product is already using this barcode.");
        }

        String updateProductSql =
                "UPDATE products SET barcode = ?, name = ?, category = ?, "
                + "brand = ?, unit_price = ? "
                + "WHERE product_id = ?";

        String updateStockSql =
                "UPDATE branch_stock SET quantity = ?, reorder_level = ?, average_cost = ? "
                + "WHERE product_id = ? AND branch_id = ?";

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = connection.prepareStatement(updateProductSql)) {
                    stmt.setString(1, barcode.trim());
                    stmt.setString(2, name.trim());
                    stmt.setString(3, category.trim());
                    stmt.setString(4, brand == null ? "" : brand.trim());
                    stmt.setString(5, unitPrice.toPlainString());
                    stmt.setString(6, productId.trim());
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateStockSql)) {
                    stmt.setInt(1, stock);
                    stmt.setInt(2, reorderLevel);
                    stmt.setString(3, cost.toPlainString());
                    stmt.setString(4, productId.trim());
                    stmt.setInt(5, MAIN_SHOP_ID);
                    stmt.executeUpdate();
                }

                connection.commit();
                invalidateCache();
                refreshStructuresFromDatabase();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean archiveProduct(String productId) throws SQLException {
        if (productId == null || productId.trim().isEmpty()) {
            throw new SQLException("Select a product to archive.");
        }

        String sql = "UPDATE products SET is_active = 0 WHERE product_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, productId.trim());
            boolean updated = stmt.executeUpdate() > 0;
            if (updated) {
                invalidateCache();
            }
            return updated;
        }
    }

    private String generateNextProductId() throws SQLException {
        String sql = "SELECT product_id FROM products WHERE product_id LIKE 'P%'";
        int maxNum = 0;

        try (Connection connection = DatabaseManager.getConnection();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.length() > 1) {
                    try {
                        int num = Integer.parseInt(id.substring(1));
                        if (num > maxNum) {
                            maxNum = num;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return String.format("P%03d", maxNum + 1);
    }

    private void validateProductInputs(
            String barcode,
            String name,
            String category,
            String brand,
            int stock,
            BigDecimal cost,
            BigDecimal price,
            int reorderLevel) throws SQLException {

        if (name == null || name.trim().isEmpty()) {
            throw new SQLException("Product Name is required.");
        }
        if (category == null || category.trim().isEmpty()
                || "Select Category".equalsIgnoreCase(category.trim())) {
            throw new SQLException("Please select a valid Category.");
        }
        if (barcode == null || barcode.trim().isEmpty()) {
            throw new SQLException("Barcode is required.");
        }
        if (stock < 0 || reorderLevel < 0) {
            throw new SQLException("Stock and Reorder Level cannot be negative.");
        }
        if (cost == null || cost.compareTo(BigDecimal.ZERO) < 0) {
            throw new SQLException("Unit Cost cannot be negative.");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SQLException("Sale Price must be greater than zero.");
        }
    }

    private Product mapRowToProduct(ResultSet rs) throws SQLException {
        return new Product(
                rs.getString("product_id"),
                rs.getString("barcode"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("brand"),
                rs.getInt("quantity"),
                new BigDecimal(rs.getString("unit_price")),
                new BigDecimal(rs.getString("average_cost")),
                rs.getInt("reorder_level")
        );
    }
}