/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
public class InventoryManager {
    private static final int MAIN_SHOP_ID = 1;
    private final ProductManager productManager =new ProductManager();
    /*
     * CUSTOM UNDO STACK
     */
    private static String[] stackProductIds = new String[10];
    private static String[] stackActionTypes = new String[10];
    private static int[] stackStockChanges = new int[10];
    private static String[] stackSuppliers = new String[10];
    private static String[] stackNotes = new String[10];
    private static int stackTop = -1;

    /*
     * CUSTOM REDO STACK
     */
    private static String[] redoProductIds = new String[10];
    private static String[] redoActionTypes = new String[10];
    private static int[] redoStockChanges = new int[10];
    private static String[] redoSuppliers = new String[10];
    private static String[] redoNotes = new String[10];
    private static int redoTop = -1;

    /*
     * CUSTOM PRIORITY QUEUE / MAX-HEAP
     * Highest priority low-stock product heap ke root par hota hai.
     */
    private Product[] priorityHeap = new Product[10];
    private int[] priorityScores = new int[10];
    private int priorityHeapSize = 0;

    public Product[] getInventoryProducts() throws SQLException {
        return productManager.getAllProducts();
    }
    /*
     * Products ko priority order mein return karta hai.
     * Highest priority product first hoga.
     */
    public Product[] getInventoryProductsByPriority()
        throws SQLException {
        Product[] products = productManager.getAllProducts();
        buildPriorityQueue(products);
        Product[] sortedProducts =new Product[products.length];
        int index = 0;
        while (priorityHeapSize > 0) {
            sortedProducts[index] =extractHighestPriorityProduct();
            index++;
        }
        return sortedProducts;
    }

    public void changeStock(String productCode,String actionType,int enteredQuantity,String supplierName,String notes) 
        throws SQLException {
            validateProductCode(productCode);
            validateActionType(actionType);
            validateQuantity(actionType, enteredQuantity);
            validateSupplier(actionType, supplierName);
            validateNotes(notes);
        Product product = productManager.findByProductId(productCode.trim());
        if (product == null) {
            product = productManager.findByBarcode(productCode.trim());
        }
        if (product == null) {
            throw new SQLException("Product was not found.\n"+ "Enter a valid Product ID or Barcode.");
        }
        int stockChange = getStockChange(actionType,enteredQuantity);
        String supplier = supplierName == null
                ? "": supplierName.trim();
        String cleanNotes = notes == null
                ? "": notes.trim();
        applyDatabaseStockChange(product.getProductId(),actionType.trim(),stockChange,supplier,cleanNotes);
        /*
         * New stock action ke baad purani redo history invalid hoti hai.
         */
        clearRedoStack();
        /*
         * PUSH operation:
         * Successful action Undo Stack mein store hoti hai.
         */
        pushStockAction(product.getProductId(),actionType.trim(),stockChange,supplier,cleanNotes);
    }

    /*
     * UNDO:
     * Undo Stack se POP hota hai aur Redo Stack mein PUSH hota hai.
     */
    public String undoLastStockAction() throws SQLException {
        if (stackTop == -1) {
            throw new SQLException("No inventory action is available to undo.");
        }
        String productId = stackProductIds[stackTop];
        String actionType = stackActionTypes[stackTop];
        int originalChange = stackStockChanges[stackTop];
        String supplier = stackSuppliers[stackTop];
        String notes = stackNotes[stackTop];
        int reverseChange = -originalChange;
        applyDatabaseStockChange(productId,"Undo " + actionType,reverseChange,supplier,"Undo of " + actionType+ ". Original notes: " + notes);
        pushRedoAction(productId,actionType,originalChange,supplier,notes);
        popStockAction();
        return "Undo successful.\n"+ "Product: " + productId+ "\nStock change reversed: "+ formatChange(reverseChange);
    }
    /*
     * REDO:
     * Redo Stack se POP hota hai aur Undo Stack mein PUSH hota hai.
     */
    public String redoLastStockAction() throws SQLException {
        if (redoTop == -1) {
            throw new SQLException("No inventory action is available to redo.");
        }
        String productId = redoProductIds[redoTop];
        String actionType = redoActionTypes[redoTop];
        int originalChange = redoStockChanges[redoTop];
        String supplier = redoSuppliers[redoTop];
        String notes = redoNotes[redoTop];
        applyDatabaseStockChange(productId,"Redo " + actionType,originalChange,supplier,"Redo of " + actionType+ ". Original notes: " + notes);
        pushStockAction(productId, actionType, originalChange, supplier, notes);
        popRedoAction();
        return "Redo successful.\n"+ "Product: " + productId+ "\nStock change applied again: "+ formatChange(originalChange);
    }
    
    public int getStockStackSize() {
        return stackTop + 1;
    }
    public int getRedoStackSize() {
        return redoTop + 1;
    }
    public String getLastStockActionDescription() {
        if (stackTop == -1) {
            return "No stock action available.";
        }
        return stackActionTypes[stackTop]+ " | Product: " + stackProductIds[stackTop]+ " | Change: "+ formatChange(stackStockChanges[stackTop]);
    }
    public String getLastRedoActionDescription() {
        if (redoTop == -1) {
            return "No redo action available.";
        }
        return redoActionTypes[redoTop]+ " | Product: " + redoProductIds[redoTop]+ " | Change: "+ formatChange(redoStockChanges[redoTop]);
    }
    /*
     * Highest-priority product ki information.
     */
    public String getTopRestockPriorityMessage()
        throws SQLException {
        Product[] products =getInventoryProductsByPriority();
        for (int i = 0; i < products.length; i++) {
            Product product = products[i];
            int score =calculatePriorityScore(product);
            if (score > 0) {
                return "Restock First: "+ product.getName()+ "\nProduct ID: "+ product.getProductId()
                        + "\nCurrent Stock: "+ product.getQuantity()+ "\nReorder Level: "
                        + product.getReorderLevel()+ "\nPriority Score: "+ score;
            }
        }
        return "No product currently needs restocking.";
    }
    /*
     * Priority formula:
     *
     * Out of stock gets highest priority.
     * Larger shortage gets higher priority.
     * Higher sold quantity means higher demand.
     */
    private int calculatePriorityScore(Product product)
        throws SQLException {
        int stock = product.getQuantity();
        int reorderLevel = product.getReorderLevel();
        if (stock > reorderLevel) {
            return 0;
        }
        int shortage = reorderLevel - stock;
        int totalSoldQuantity =getTotalSoldQuantity( product.getProductId());
        int score = 1000+ (shortage * 100)+ totalSoldQuantity;
        if (stock == 0) {
            score += 10000;
        }
        return score;
    }
    /*
     * Demand sale_items table se calculate hoti hai.
     */
    private int getTotalSoldQuantity(String productId)
        throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity), 0) " + "FROM sale_items " + "WHERE product_id = ?";
        try (Connection connection =DatabaseManager.getConnection();
            PreparedStatement statement =connection.prepareStatement(sql)) {
            statement.setString(1, productId);
            try (java.sql.ResultSet resultSet =statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }
        return 0;
    }
    /*
     * Priority Queue / Max-Heap build.
     */
    private void buildPriorityQueue(Product[] products)
        throws SQLException {
        priorityHeapSize = 0;
        for (int i = 0; i < products.length; i++) {
            insertIntoPriorityQueue(products[i]);
        }
    }
    /*
     * Heap INSERT operation.
     */
    private void insertIntoPriorityQueue(Product product)
        throws SQLException {
        if (priorityHeapSize == priorityHeap.length) {
            growPriorityHeap();
        }
        int score = calculatePriorityScore(product);
        int index = priorityHeapSize;
        priorityHeap[index] = product;
        priorityScores[index] = score;
        priorityHeapSize++;
        heapifyUp(index);
    }
    /*
     * Heap EXTRACT-MAX operation.
     */
    private Product extractHighestPriorityProduct() {
        if (priorityHeapSize == 0) {
            return null;
        }
        Product highestPriorityProduct =priorityHeap[0];
        priorityHeapSize--;
        if (priorityHeapSize > 0) {
            priorityHeap[0] =priorityHeap[priorityHeapSize];
            priorityScores[0] =priorityScores[priorityHeapSize];
            heapifyDown(0);
        }
        priorityHeap[priorityHeapSize] = null;
        priorityScores[priorityHeapSize] = 0;
        return highestPriorityProduct;
    }

    private void heapifyUp(int childIndex) {
        while (childIndex > 0) {
            int parentIndex =(childIndex - 1) / 2;
            if (priorityScores[childIndex]<= priorityScores[parentIndex]) {
                break;
            }
            swapHeapItems(childIndex, parentIndex);
            childIndex = parentIndex;
        }
    }

    private void heapifyDown(int parentIndex) {
        while (true) {
            int leftChild =(parentIndex * 2) + 1;
            int rightChild =(parentIndex * 2) + 2;
            int largest = parentIndex;
            if (leftChild < priorityHeapSize && priorityScores[leftChild]> priorityScores[largest]) {
                largest = leftChild;
            }
            if (rightChild < priorityHeapSize && priorityScores[rightChild] > priorityScores[largest]) {
                largest = rightChild;
            }
            if (largest == parentIndex) {
                break;
            }
            swapHeapItems(parentIndex, largest);
            parentIndex = largest;
        }
    }

    private void swapHeapItems( int firstIndex, int secondIndex) {
        Product temporaryProduct = priorityHeap[firstIndex];
        priorityHeap[firstIndex] = priorityHeap[secondIndex];
        priorityHeap[secondIndex] =temporaryProduct;
        int temporaryScore =priorityScores[firstIndex];
        priorityScores[firstIndex] = priorityScores[secondIndex];
        priorityScores[secondIndex] =temporaryScore;
    }
    private void growPriorityHeap() {
        Product[] largerHeap =new Product[priorityHeap.length * 2];
        int[] largerScores = new int[priorityScores.length * 2];
        for (int i = 0; i < priorityHeap.length; i++) {
            largerHeap[i] = priorityHeap[i];
            largerScores[i] = priorityScores[i];
        }
        priorityHeap = largerHeap;
        priorityScores = largerScores;
    }

    /*
     * Common database method for normal stock change,
     * Undo and Redo.
     */
    private void applyDatabaseStockChange(String productId,String actionType,int stockChange,String supplier,String notes) 
            throws SQLException {
        String updateStockSql =
                "UPDATE branch_stock "
                + "SET quantity = quantity + ? "
                + "WHERE product_id = ? AND branch_id = ? "
                + "AND quantity + ? >= 0";
        String insertAdjustmentSql =
                "INSERT INTO stock_adjustments "
                + "(branch_id, product_id, action_type, "
                + "quantity_change, supplier_name, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement updateStatement =connection.prepareStatement(updateStockSql);
                PreparedStatement adjustmentStatement =connection.prepareStatement(insertAdjustmentSql)) {
                updateStatement.setInt(1, stockChange);
                updateStatement.setString(2, productId);
                updateStatement.setInt(3, MAIN_SHOP_ID);
                updateStatement.setInt(4, stockChange);
                if (updateStatement.executeUpdate() != 1) {
                    throw new SQLException("Stock cannot become less than zero.");
                }
                adjustmentStatement.setInt(1, MAIN_SHOP_ID);
                adjustmentStatement.setString(2, productId);
                adjustmentStatement.setString(3, actionType);
                adjustmentStatement.setInt(4, stockChange);
                adjustmentStatement.setString(5,supplier == null ? "" : supplier);
                adjustmentStatement.setString(6,notes == null ? "" : notes);
                adjustmentStatement.executeUpdate();
                connection.commit();
                ProductManager.invalidateCache();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
    /*
     * UNDO STACK METHODS
     */

    private static void pushStockAction(String productId,String actionType,int stockChange,String supplierName,String notes) {
        if (stackTop == stackProductIds.length - 1) {
            growStockStack();
        }
        stackTop++;
        stackProductIds[stackTop] = productId;
        stackActionTypes[stackTop] = actionType;
        stackStockChanges[stackTop] = stockChange;
        stackSuppliers[stackTop] = supplierName;
        stackNotes[stackTop] = notes;
    }

    private static void popStockAction() {
        if (stackTop == -1) {
            return;
        }
        stackProductIds[stackTop] = null;
        stackActionTypes[stackTop] = null;
        stackStockChanges[stackTop] = 0;
        stackSuppliers[stackTop] = null;
        stackNotes[stackTop] = null;
        stackTop--;
    }

    private static void growStockStack() {
        int newSize = stackProductIds.length * 2;
        String[] newProductIds = new String[newSize];
        String[] newActionTypes = new String[newSize];
        int[] newStockChanges = new int[newSize];
        String[] newSuppliers = new String[newSize];
        String[] newNotes = new String[newSize];
        for (int i = 0; i <= stackTop; i++) {
            newProductIds[i] = stackProductIds[i];
            newActionTypes[i] = stackActionTypes[i];
            newStockChanges[i] = stackStockChanges[i];
            newSuppliers[i] = stackSuppliers[i];
            newNotes[i] = stackNotes[i];
        }
        stackProductIds = newProductIds;
        stackActionTypes = newActionTypes;
        stackStockChanges = newStockChanges;
        stackSuppliers = newSuppliers;
        stackNotes = newNotes;
    }
    /*
     * REDO STACK METHODS
     */

    private static void pushRedoAction(String productId,String actionType,int stockChange,String supplierName, String notes) {
        if (redoTop == redoProductIds.length - 1) {
            growRedoStack();
        }
        redoTop++;
        redoProductIds[redoTop] = productId;
        redoActionTypes[redoTop] = actionType;
        redoStockChanges[redoTop] = stockChange;
        redoSuppliers[redoTop] = supplierName;
        redoNotes[redoTop] = notes;
    }

    private static void popRedoAction() {
        if (redoTop == -1) {
            return;
        }
        redoProductIds[redoTop] = null;
        redoActionTypes[redoTop] = null;
        redoStockChanges[redoTop] = 0;
        redoSuppliers[redoTop] = null;
        redoNotes[redoTop] = null;
        redoTop--;
    }

    private static void clearRedoStack() {
        for (int i = 0; i <= redoTop; i++) {
            redoProductIds[i] = null;
            redoActionTypes[i] = null;
            redoStockChanges[i] = 0;
            redoSuppliers[i] = null;
            redoNotes[i] = null;
        }
        redoTop = -1;
    }

    private static void growRedoStack() {
        int newSize = redoProductIds.length * 2;
        String[] newProductIds = new String[newSize];
        String[] newActionTypes = new String[newSize];
        int[] newStockChanges = new int[newSize];
        String[] newSuppliers = new String[newSize];
        String[] newNotes = new String[newSize];
        for (int i = 0; i <= redoTop; i++) {
            newProductIds[i] = redoProductIds[i];
            newActionTypes[i] = redoActionTypes[i];
            newStockChanges[i] = redoStockChanges[i];
            newSuppliers[i] = redoSuppliers[i];
            newNotes[i] = redoNotes[i];
        }
        redoProductIds = newProductIds;
        redoActionTypes = newActionTypes;
        redoStockChanges = newStockChanges;
        redoSuppliers = newSuppliers;
        redoNotes = newNotes;
    }
    /*
     * VALIDATION METHODS
     */

    private void validateProductCode(String productCode)
            throws SQLException {
        if (productCode == null|| productCode.trim().isEmpty()) {
            throw new SQLException("Product ID or Barcode is required.");
        }
        String cleanCode = productCode.trim();
        boolean productIdValid =cleanCode.matches("P\\d+");
        boolean barcodeValid =cleanCode.matches("[A-Za-z0-9][A-Za-z0-9 -]{2,28}[A-Za-z0-9]");
        if (!productIdValid && !barcodeValid) {
            throw new SQLException("Enter a valid Product ID or Barcode.\n"+ "Examples: P001, PEN-1001, "+ "SVR 2 Urdu or 10001");
        }
    }

    private void validateActionType(String actionType)
            throws SQLException {
        if (actionType == null || (!"Restock".equalsIgnoreCase(actionType)
                && !"Remove/Damage".equalsIgnoreCase(actionType) && !"Adjust".equalsIgnoreCase(actionType))) {
            throw new SQLException("Please select a valid action type.");
        }
    }

    private void validateQuantity(String actionType,int quantity) throws SQLException {
        if ("Adjust".equalsIgnoreCase(actionType)) {
            if (quantity == 0) {
                throw new SQLException("Adjustment quantity cannot be zero.\n"+ "Use +5 to add or -5 to remove.");
            }
        } else if (quantity <= 0) {
            throw new SQLException( "Quantity must be a positive whole number.");
        }
    }

    private void validateSupplier( String actionType, String supplierName) throws SQLException {
        String cleanSupplier = supplierName == null
                ? "" : supplierName.trim();
        if ("Restock".equalsIgnoreCase(actionType) && cleanSupplier.isEmpty()) {
            throw new SQLException( "Supplier name is required for restocking.");
        }
        if (!cleanSupplier.isEmpty() && !cleanSupplier.matches( "[A-Za-z0-9&'().\\- ]{2,60}")) {
            throw new SQLException( "Supplier name contains invalid characters.");
        }
        if (!cleanSupplier.isEmpty() && !cleanSupplier.matches(".*[A-Za-z].*")) {
            throw new SQLException( "Supplier name must contain at least one letter.");
        }
    }

    private void validateNotes(String notes)
            throws SQLException {
        if (notes == null || notes.trim().isEmpty()) {
            return;
        }
        if (notes.trim().length() > 250) {
            throw new SQLException( "Notes cannot contain more than 250 characters.");
        }
    }

    private int getStockChange( String actionType, int enteredQuantity) {
        if ("Restock".equalsIgnoreCase(actionType)) {
            return enteredQuantity;
        }
        if ("Remove/Damage".equalsIgnoreCase(actionType)) {
            return -enteredQuantity;
        }
        return enteredQuantity;
    }

    private String formatChange(int stockChange) {
        if (stockChange > 0) {
            return "+" + stockChange;
        }
        return String.valueOf(stockChange);
    }
}