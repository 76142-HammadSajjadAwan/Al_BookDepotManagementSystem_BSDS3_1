/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotcli.InventoryManager;
import com.mycompany.bookdepotcli.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import javax.swing.table.DefaultTableModel;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import javax.swing.JTable;
/**
 *
 * @author Hammad Sajjad Awan
 */
public class InventoryFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(InventoryFrame.class.getName());
    private final InventoryManager inventoryManager = new InventoryManager();
    /**
     * Creates new form InventoryFrame
     */
public InventoryFrame() {
        initComponents();
        loadInventoryData();
        javax.swing.JScrollPane sp = new javax.swing.JScrollPane(MainPanel);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(20);
        sp.setVerticalScrollBarPolicy(javax.swing.JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        sp.setHorizontalScrollBarPolicy(javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        // 850 fix height ki jagah table ke mutabiq exact height set karein
        MainPanel.setSize(new java.awt.Dimension(1100, 850));
        MainPanel.doLayout();
        int exactHeight = jScrollPane1.getY() + jScrollPane1.getHeight() + 20;
        MainPanel.setPreferredSize(new java.awt.Dimension(1100, exactHeight));

        setContentPane(sp);
        this.setExtendedState(javax.swing.JFrame.MAXIMIZED_BOTH);
        Table.setDefaultEditor(Object.class, null);
    }
    private void loadInventoryData() {
        DefaultTableModel model =(DefaultTableModel) Table.getModel();
        model.setRowCount(0);
    try {
        Product[] products =
        inventoryManager.getInventoryProductsByPriority();
        int totalItems = products.length;
        int totalUnits = 0;
        int lowStockItems = 0;
        BigDecimal totalValue = BigDecimal.ZERO;
        for (int i = 0; i < products.length; i++) {
            Product product = products[i];
            BigDecimal unitCost = product.getAverageCost() == null
                    ? BigDecimal.ZERO: product.getAverageCost();
            BigDecimal itemValue = unitCost.multiply(BigDecimal.valueOf(product.getQuantity()));
            totalUnits += product.getQuantity();
            totalValue = totalValue.add(itemValue);
            String status;
            if (product.getQuantity() == 0) {
                status = "Out of Stock";
                lowStockItems++;
            } else if (product.getQuantity()<= product.getReorderLevel()) {
                status = "Low Stock";
                lowStockItems++;
            } else {
                status = "In Stock";
            }
            model.addRow(new Object[]{
                product.getProductId(),
                product.getBarcode(),
                product.getName(),
                product.getCategory(),
                product.getQuantity(),
                product.getReorderLevel(),
                unitCost.toPlainString(),
                itemValue.toPlainString(),
                status});
        }
        jLabel12.setText(String.valueOf(totalItems));
        jLabel13.setText("Rs. " + totalValue.setScale(2, RoundingMode.HALF_UP).toPlainString());
        jLabel14.setText(String.valueOf(lowStockItems));
        jLabel15.setText(String.valueOf(totalUnits));
    } catch (SQLException e) {
        javax.swing.JOptionPane.showMessageDialog(this,"Could not load inventory:\n" + e.getMessage(),"Inventory Error",javax.swing.JOptionPane.ERROR_MESSAGE);
    }
}
        private void clearAdjustmentFields() {
    productTextField.setText("");
    quantityTextField.setText("");
    supplierTextField.setText("");
    notesTextField.setText("");

    actionComboBox.setSelectedIndex(0);
    Table.clearSelection();

    productTextField.requestFocus();
}
    private void processInventoryChange(String actionType) {
        String productCode = productTextField.getText().trim();
        String quantityText = quantityTextField.getText().trim();
        String supplier = supplierTextField.getText().trim();
        String notes = notesTextField.getText().trim();
        if (productCode.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(this,"Please enter Product ID or Barcode.\n"+ "Example: P001 or ABC-1001",
                    "Missing Product",javax.swing.JOptionPane.WARNING_MESSAGE);
                    productTextField.requestFocus();
            return;
        }
        if (quantityText.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(this,"Please enter quantity.","Missing Quantity",javax.swing.JOptionPane.WARNING_MESSAGE);
            quantityTextField.requestFocus();
            return;
        }
        try {
            int quantity = Integer.parseInt(quantityText);
            int confirm = javax.swing.JOptionPane.showConfirmDialog(this,"Action: " + actionType+ "\nProduct: " + productCode
                    + "\nQuantity: " + quantity+ "\n\nDo you want to continue?","Confirm Stock Change",
                    javax.swing.JOptionPane.YES_NO_OPTION,javax.swing.JOptionPane.QUESTION_MESSAGE);
            if (confirm != javax.swing.JOptionPane.YES_OPTION) {
                return;
            }
            inventoryManager.changeStock(productCode,actionType,quantity,supplier,notes);
            loadInventoryData();
            clearAdjustmentFields();
            javax.swing.JOptionPane.showMessageDialog(this,"Stock updated successfully.");
        } catch (NumberFormatException e) {
            javax.swing.JOptionPane.showMessageDialog(this,"Quantity must be a whole number.\n"
                    + "Examples: 5, 10, -3","Invalid Quantity",javax.swing.JOptionPane.ERROR_MESSAGE);
            quantityTextField.requestFocus();
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this,e.getMessage(),"Inventory Validation Error",javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }
    private void applyInventoryFilters() {
    loadInventoryData();
    String search = searchTextField.getText().trim().toLowerCase();
    if (search.equals("search by product name or barcode")) search = "";
    String selectedCategory = categoryComboBox.getSelectedItem().toString().trim();
    boolean allCategories = selectedCategory.isEmpty()|| "Select Category".equalsIgnoreCase(selectedCategory);
    DefaultTableModel model =(DefaultTableModel) Table.getModel();
    for (int row = model.getRowCount() - 1; row >= 0; row--) {
        String productId = String.valueOf(model.getValueAt(row, 0)).toLowerCase();
        String barcode = String.valueOf(model.getValueAt(row, 1)).toLowerCase();
        String productName = String.valueOf(model.getValueAt(row, 2)).toLowerCase();
        String category = String.valueOf(model.getValueAt(row, 3));
        boolean searchMatched = search.isEmpty()|| productId.contains(search)|| barcode.contains(search)
                || productName.contains(search)|| category.toLowerCase().contains(search);
        boolean categoryMatched = allCategories|| category.equalsIgnoreCase(selectedCategory);
        if (!searchMatched || !categoryMatched) {
            model.removeRow(row);
        }
    }
}
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane2 = new javax.swing.JScrollPane();
        MainPanel = new javax.swing.JPanel();
        headingPanel = new javax.swing.JPanel();
        badrLabel = new javax.swing.JLabel();
        inventoryLabel = new javax.swing.JLabel();
        backButton = new javax.swing.JButton() {
            private boolean hovered = false;
            {
                super.setContentAreaFilled(false);
                super.setBorderPainted(false);
                super.setFocusPainted(false);
                super.setOpaque(false);
                setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
                addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseEntered(java.awt.event.MouseEvent e) {
                        hovered = true;
                        repaint();
                    }
                    @Override
                    public void mouseExited(java.awt.event.MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }
            @Override public void updateUI() { setUI(new javax.swing.plaf.basic.BasicButtonUI()); }
            @Override public void setContentAreaFilled(boolean b) { super.setContentAreaFilled(false); }
            @Override public void setBorderPainted(boolean b) { super.setBorderPainted(false); }
            @Override public void setOpaque(boolean isOpaque) { super.setOpaque(false); }
            @Override public void setBorder(javax.swing.border.Border border) {}
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight()) - 2;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                if (getModel().isPressed()) {
                    g2.setColor(new java.awt.Color(255, 255, 255, 80));
                    g2.fillOval(x, y, size, size);
                } else if (hovered) {
                    g2.setColor(new java.awt.Color(255, 255, 255, 45));
                    g2.fillOval(x, y, size, size);
                }
                g2.setColor(java.awt.Color.WHITE);
                g2.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.drawLine(cx - 6, cy, cx + 6, cy);
                g2.drawLine(cx - 6, cy, cx - 1, cy - 5);
                g2.drawLine(cx - 6, cy, cx - 1, cy + 5);
                g2.dispose();
            }
        };
        Panel = new javax.swing.JPanel();
        totalItemsPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        jLabel9 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        totalValuesPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        jLabel1 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        lowStockPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        jLabel10 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        totalStockUnitPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        jLabel11 = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        stockAdjustmentPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        productLabel = new javax.swing.JLabel();
        productTextField = new javax.swing.JTextField();
        actionLabel = new javax.swing.JLabel();
        actionComboBox = new javax.swing.JComboBox<>();
        quantityLabel = new javax.swing.JLabel();
        quantityTextField = new javax.swing.JTextField();
        supplierLabel = new javax.swing.JLabel();
        supplierTextField = new javax.swing.JTextField();
        notesLabel = new javax.swing.JLabel();
        notesTextField = new javax.swing.JTextField();
        barcodeLabel = new javax.swing.JLabel();
        barcodeButton = new javax.swing.JButton();
        undoLabel = new javax.swing.JLabel();
        btnUndoLastAdjustment = new javax.swing.JButton();
        redoLabel = new javax.swing.JLabel();
        btnRedoLastAdjustment = new javax.swing.JButton();
        buttonsPanel = new javax.swing.JPanel();
        restockButton = new javax.swing.JButton();
        adjustButton = new javax.swing.JButton();
        printReportButton = new javax.swing.JButton();
        clearButton = new javax.swing.JButton();
        searchTextField = new javax.swing.JTextField();
        categoryLabel = new javax.swing.JLabel();
        categoryComboBox = new javax.swing.JComboBox<>();
        jScrollPane1 = new javax.swing.JScrollPane();
        Table = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("AL-BADR BOOK DEPOT");
        setPreferredSize(new java.awt.Dimension(500, 300));

        jScrollPane2.setPreferredSize(new java.awt.Dimension(1207, 644));

        MainPanel.setBackground(new java.awt.Color(245, 242, 232));
        MainPanel.setMaximumSize(new java.awt.Dimension(32767, 2500));
        MainPanel.setPreferredSize(new java.awt.Dimension(1205, 642));

        headingPanel.setBackground(new java.awt.Color(0, 0, 102));

        badrLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        badrLabel.setForeground(new java.awt.Color(255, 255, 255));
        badrLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        badrLabel.setText("AL-BADR BOOK DEPOT");

        inventoryLabel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        inventoryLabel.setForeground(new java.awt.Color(232, 168, 56));
        inventoryLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        inventoryLabel.setText("Inventory And Stock Control");

        backButton.setBackground(new java.awt.Color(245, 242, 232));
        backButton.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        backButton.setForeground(new java.awt.Color(255, 255, 255));
        backButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/arrow.png.jpeg"))); // NOI18N
        backButton.setBorder(null);
        backButton.setBorderPainted(false);
        backButton.setContentAreaFilled(false);
        backButton.setFocusPainted(false);
        backButton.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                backButtonMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                backButtonMouseExited(evt);
            }
        });
        backButton.addActionListener(this::backButtonActionPerformed);

        javax.swing.GroupLayout headingPanelLayout = new javax.swing.GroupLayout(headingPanel);
        headingPanel.setLayout(headingPanelLayout);
        headingPanelLayout.setHorizontalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headingPanelLayout.createSequentialGroup()
                .addComponent(backButton, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(inventoryLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(headingPanelLayout.createSequentialGroup()
                        .addComponent(badrLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addContainerGap())))
        );
        headingPanelLayout.setVerticalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(backButton)
                    .addComponent(badrLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(inventoryLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        Panel.setBackground(new java.awt.Color(245, 242, 232));
        Panel.setLayout(new java.awt.GridLayout(1, 4, 16, 0));

        totalItemsPanel.setBackground(new java.awt.Color(255, 255, 255));
        totalItemsPanel.setOpaque(false);

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(0, 0, 102));
        jLabel9.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel9.setText("Total Items");

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(0, 0, 0));
        jLabel12.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel12.setText("0");

        jLabel2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-total-items-32.png"))); // NOI18N

        javax.swing.GroupLayout totalItemsPanelLayout = new javax.swing.GroupLayout(totalItemsPanel);
        totalItemsPanel.setLayout(totalItemsPanelLayout);
        totalItemsPanelLayout.setHorizontalGroup(
            totalItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, totalItemsPanelLayout.createSequentialGroup()
                .addContainerGap(54, Short.MAX_VALUE)
                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(totalItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, 188, Short.MAX_VALUE))
                .addContainerGap())
        );
        totalItemsPanelLayout.setVerticalGroup(
            totalItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(totalItemsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(totalItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(totalItemsPanelLayout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(totalItemsPanelLayout.createSequentialGroup()
                        .addComponent(jLabel9, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, 47, Short.MAX_VALUE)))
                .addContainerGap())
        );

        Panel.add(totalItemsPanel);

        totalValuesPanel.setBackground(new java.awt.Color(255, 255, 255));
        totalValuesPanel.setOpaque(false);

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 0, 102));
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel1.setText("Total Values (Rs.)");

        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(0, 0, 0));
        jLabel13.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel13.setText("Rs. 0");

        jLabel3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-total-values-32.png"))); // NOI18N

        javax.swing.GroupLayout totalValuesPanelLayout = new javax.swing.GroupLayout(totalValuesPanel);
        totalValuesPanel.setLayout(totalValuesPanelLayout);
        totalValuesPanelLayout.setHorizontalGroup(
            totalValuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, totalValuesPanelLayout.createSequentialGroup()
                .addContainerGap(62, Short.MAX_VALUE)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(totalValuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, 180, Short.MAX_VALUE))
                .addContainerGap())
        );
        totalValuesPanelLayout.setVerticalGroup(
            totalValuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(totalValuesPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(totalValuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(totalValuesPanelLayout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(totalValuesPanelLayout.createSequentialGroup()
                        .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, 47, Short.MAX_VALUE)))
                .addContainerGap())
        );

        Panel.add(totalValuesPanel);

        lowStockPanel.setBackground(new java.awt.Color(255, 255, 255));
        lowStockPanel.setOpaque(false);

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(0, 0, 102));
        jLabel10.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel10.setText("Low Stock");

        jLabel14.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel14.setForeground(new java.awt.Color(0, 0, 0));
        jLabel14.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel14.setText("0");

        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-low-stock-32.png"))); // NOI18N

        javax.swing.GroupLayout lowStockPanelLayout = new javax.swing.GroupLayout(lowStockPanel);
        lowStockPanel.setLayout(lowStockPanelLayout);
        lowStockPanelLayout.setHorizontalGroup(
            lowStockPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, lowStockPanelLayout.createSequentialGroup()
                .addContainerGap(57, Short.MAX_VALUE)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(lowStockPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, 185, Short.MAX_VALUE))
                .addContainerGap())
        );
        lowStockPanelLayout.setVerticalGroup(
            lowStockPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lowStockPanelLayout.createSequentialGroup()
                .addGroup(lowStockPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(lowStockPanelLayout.createSequentialGroup()
                        .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, 47, Short.MAX_VALUE))
                    .addGroup(lowStockPanelLayout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addComponent(jLabel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap())
        );

        Panel.add(lowStockPanel);

        totalStockUnitPanel.setBackground(new java.awt.Color(255, 255, 255));
        totalStockUnitPanel.setOpaque(false);

        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(0, 0, 102));
        jLabel11.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel11.setText("Total Stock Units");

        jLabel15.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel15.setForeground(new java.awt.Color(0, 0, 0));
        jLabel15.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel15.setText("0");

        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-stock-units-32.png"))); // NOI18N

        javax.swing.GroupLayout totalStockUnitPanelLayout = new javax.swing.GroupLayout(totalStockUnitPanel);
        totalStockUnitPanel.setLayout(totalStockUnitPanelLayout);
        totalStockUnitPanelLayout.setHorizontalGroup(
            totalStockUnitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, totalStockUnitPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(totalStockUnitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, 192, Short.MAX_VALUE)
                    .addComponent(jLabel15, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        totalStockUnitPanelLayout.setVerticalGroup(
            totalStockUnitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(totalStockUnitPanelLayout.createSequentialGroup()
                .addGroup(totalStockUnitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(totalStockUnitPanelLayout.createSequentialGroup()
                        .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(12, 12, 12)
                        .addComponent(jLabel15, javax.swing.GroupLayout.DEFAULT_SIZE, 47, Short.MAX_VALUE))
                    .addGroup(totalStockUnitPanelLayout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap())
        );

        Panel.add(totalStockUnitPanel);

        stockAdjustmentPanel.setBackground(new java.awt.Color(255, 255, 255));
        stockAdjustmentPanel.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Stock Adjustment", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(0, 0, 102))); // NOI18N
        stockAdjustmentPanel.setOpaque(false);

        productLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        productLabel.setForeground(new java.awt.Color(0, 0, 0));
        productLabel.setText("Product/Barcode");

        productTextField.setBackground(new java.awt.Color(255, 255, 255));
        productTextField.setForeground(new java.awt.Color(0, 0, 0));
        productTextField.setBorder(null);
        productTextField.setOpaque(false);
        productTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            new javax.swing.border.AbstractBorder() {
                @Override
                public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new java.awt.Color(200, 200, 200));
                    g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                    g2.dispose();
                }
            },
            javax.swing.BorderFactory.createEmptyBorder(4, 12, 4, 12)));

    actionLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    actionLabel.setForeground(new java.awt.Color(0, 0, 0));
    actionLabel.setText("Action Type");

    actionComboBox.setBackground(new java.awt.Color(255, 255, 255));
    actionComboBox.setForeground(new java.awt.Color(0, 0, 0));
    actionComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Restock", "Remove/Damage", "Adjust" }));
    actionComboBox.setBorder(null);
    actionComboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
        @Override
        protected javax.swing.JButton createArrowButton() {
            javax.swing.JButton b = new javax.swing.JButton() {
                @Override
                public void paint(java.awt.Graphics g) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new java.awt.Color(0, 0, 102));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 3, cy - 3, cy + 3}, 3);
                    g2.dispose();
                }
            };
            b.setBorder(null);
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            return b;
        }
    });
    actionComboBox.setBackground(java.awt.Color.WHITE);
    actionComboBox.setBorder(javax.swing.BorderFactory.createCompoundBorder(
        new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(200, 200, 200));
                g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                g2.dispose();
            }
        },
        javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 4)));
actionComboBox.addActionListener(this::actionComboBoxActionPerformed);

quantityLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
quantityLabel.setForeground(new java.awt.Color(0, 0, 0));
quantityLabel.setText("Quantity");

quantityTextField.setBackground(new java.awt.Color(255, 255, 255));
quantityTextField.setForeground(new java.awt.Color(0, 0, 0));
quantityTextField.setBorder(null);
quantityTextField.setOpaque(false);
quantityTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
    new javax.swing.border.AbstractBorder() {
        @Override
        public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new java.awt.Color(200, 200, 200));
            g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
            g2.dispose();
        }
    },
    javax.swing.BorderFactory.createEmptyBorder(4, 12, 4, 12)));
    quantityTextField.addActionListener(this::quantityTextFieldActionPerformed);

    supplierLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    supplierLabel.setForeground(new java.awt.Color(0, 0, 0));
    supplierLabel.setText("Supplier");

    supplierTextField.setBackground(new java.awt.Color(255, 255, 255));
    supplierTextField.setForeground(new java.awt.Color(0, 0, 0));
    supplierTextField.setBorder(null);
    supplierTextField.setOpaque(false);
    supplierTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
        new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(200, 200, 200));
                g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                g2.dispose();
            }
        },
        javax.swing.BorderFactory.createEmptyBorder(4, 12, 4, 12)));
supplierTextField.addActionListener(this::supplierTextFieldActionPerformed);

notesLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
notesLabel.setForeground(new java.awt.Color(0, 0, 0));
notesLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
notesLabel.setText("Notes");

notesTextField.setBackground(new java.awt.Color(255, 255, 255));
notesTextField.setFont(new java.awt.Font("Segoe UI", 0, 16)); // NOI18N
notesTextField.setForeground(new java.awt.Color(150, 150, 165));
notesTextField.setText("(Optional)");
notesTextField.setBorder(null);
notesTextField.setOpaque(false);
notesTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
    new javax.swing.border.AbstractBorder() {
        @Override
        public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new java.awt.Color(200, 200, 200));
            g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
            g2.dispose();
        }
    },
    javax.swing.BorderFactory.createEmptyBorder(4, 12, 4, 12)));
    notesTextField.addFocusListener(new java.awt.event.FocusAdapter() {
        public void focusGained(java.awt.event.FocusEvent evt) {
            notesTextFieldFocusGained(evt);
        }
        public void focusLost(java.awt.event.FocusEvent evt) {
            notesTextFieldFocusLost(evt);
        }
    });
    notesTextField.addActionListener(this::notesTextFieldActionPerformed);

    barcodeLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    barcodeLabel.setForeground(new java.awt.Color(0, 0, 0));
    barcodeLabel.setText("Barcode:");

    barcodeButton.setBackground(new java.awt.Color(0, 0, 102));
    barcodeButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    barcodeButton.setForeground(new java.awt.Color(255, 255, 255));
    barcodeButton.setText("Scan");
    barcodeButton.setBorder(null);
    barcodeButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    barcodeButton.setOpaque(false);
    barcodeButton.setBorderPainted(false);
    barcodeButton.setFocusPainted(false);
    barcodeButton.setRolloverEnabled(true);
    barcodeButton.setBackground(new java.awt.Color(0, 0, 102));
    barcodeButton.setForeground(new java.awt.Color(255, 255, 255));
    barcodeButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    barcodeButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    barcodeButton.addActionListener(this::barcodeButtonActionPerformed);

    undoLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    undoLabel.setForeground(new java.awt.Color(0, 0, 0));
    undoLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    undoLabel.setText("Undo");

    btnUndoLastAdjustment.setBackground(new java.awt.Color(0, 0, 102));
    btnUndoLastAdjustment.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    btnUndoLastAdjustment.setForeground(new java.awt.Color(255, 255, 255));
    btnUndoLastAdjustment.setText("Undo Last Adjustment");
    btnUndoLastAdjustment.setBorder(null);
    btnUndoLastAdjustment.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    btnUndoLastAdjustment.setOpaque(false);
    btnUndoLastAdjustment.setBorderPainted(false);
    btnUndoLastAdjustment.setFocusPainted(false);
    btnUndoLastAdjustment.setRolloverEnabled(true);
    btnUndoLastAdjustment.setBackground(new java.awt.Color(0, 0, 102));
    btnUndoLastAdjustment.setForeground(new java.awt.Color(255, 255, 255));
    btnUndoLastAdjustment.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    btnUndoLastAdjustment.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    btnUndoLastAdjustment.addActionListener(this::btnUndoLastAdjustmentActionPerformed);

    redoLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    redoLabel.setForeground(new java.awt.Color(0, 0, 0));
    redoLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    redoLabel.setText("Redo");

    btnRedoLastAdjustment.setBackground(new java.awt.Color(0, 0, 102));
    btnRedoLastAdjustment.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    btnRedoLastAdjustment.setForeground(new java.awt.Color(255, 255, 255));
    btnRedoLastAdjustment.setText("Redo Last Adjustment");
    btnRedoLastAdjustment.setBorder(null);
    btnRedoLastAdjustment.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    btnRedoLastAdjustment.setOpaque(false);
    btnRedoLastAdjustment.setBorderPainted(false);
    btnRedoLastAdjustment.setFocusPainted(false);
    btnRedoLastAdjustment.setRolloverEnabled(true);
    btnRedoLastAdjustment.setBackground(new java.awt.Color(0, 0, 102));
    btnRedoLastAdjustment.setForeground(new java.awt.Color(255, 255, 255));
    btnRedoLastAdjustment.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    btnRedoLastAdjustment.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    btnRedoLastAdjustment.addActionListener(this::btnRedoLastAdjustmentActionPerformed);

    javax.swing.GroupLayout stockAdjustmentPanelLayout = new javax.swing.GroupLayout(stockAdjustmentPanel);
    stockAdjustmentPanel.setLayout(stockAdjustmentPanelLayout);
    stockAdjustmentPanelLayout.setHorizontalGroup(
        stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addComponent(redoLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 119, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                    .addComponent(btnRedoLastAdjustment, javax.swing.GroupLayout.DEFAULT_SIZE, 195, Short.MAX_VALUE))
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addComponent(undoLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 119, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                    .addComponent(btnUndoLastAdjustment, javax.swing.GroupLayout.DEFAULT_SIZE, 195, Short.MAX_VALUE))
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 124, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(barcodeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(barcodeButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(productTextField, javax.swing.GroupLayout.DEFAULT_SIZE, 196, Short.MAX_VALUE))))
            .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(actionLabel)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(actionComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 133, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(quantityLabel))
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, stockAdjustmentPanelLayout.createSequentialGroup()
                    .addGap(208, 208, 208)
                    .addComponent(notesLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)))
            .addGap(26, 26, 26)
            .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addComponent(quantityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 173, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                    .addComponent(supplierLabel)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(supplierTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 173, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addComponent(notesTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 396, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
    );
    stockAdjustmentPanelLayout.setVerticalGroup(
        stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(productTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(actionLabel)
                .addComponent(actionComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(quantityLabel)
                .addComponent(quantityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(supplierLabel)
                .addComponent(supplierTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addGap(15, 15, 15)
                    .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(notesLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(barcodeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(barcodeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addGroup(stockAdjustmentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                            .addComponent(undoLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(redoLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                            .addComponent(btnUndoLastAdjustment, javax.swing.GroupLayout.DEFAULT_SIZE, 39, Short.MAX_VALUE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(btnRedoLastAdjustment, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGroup(stockAdjustmentPanelLayout.createSequentialGroup()
                    .addGap(18, 18, 18)
                    .addComponent(notesTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(0, 0, Short.MAX_VALUE)))
            .addContainerGap())
    );

    buttonsPanel.setBackground(new java.awt.Color(245, 242, 232));
    buttonsPanel.setLayout(new java.awt.GridLayout(1, 4, 10, 0));

    restockButton.setBackground(new java.awt.Color(0, 0, 102));
    restockButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    restockButton.setForeground(new java.awt.Color(255, 255, 255));
    restockButton.setText("Restock");
    restockButton.setBorder(null);
    restockButton.setMaximumSize(new java.awt.Dimension(51, 30));
    restockButton.setPreferredSize(new java.awt.Dimension(51, 32));
    restockButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    restockButton.setOpaque(false);
    restockButton.setBorderPainted(false);
    restockButton.setFocusPainted(false);
    restockButton.setRolloverEnabled(true);
    restockButton.setBackground(new java.awt.Color(0, 0, 102));
    restockButton.setForeground(new java.awt.Color(255, 255, 255));
    restockButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    restockButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    restockButton.addActionListener(this::restockButtonActionPerformed);
    buttonsPanel.add(restockButton);

    adjustButton.setBackground(new java.awt.Color(0, 0, 102));
    adjustButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    adjustButton.setForeground(new java.awt.Color(255, 255, 255));
    adjustButton.setText("Adjust");
    adjustButton.setBorder(null);
    adjustButton.setMaximumSize(new java.awt.Dimension(43, 20));
    adjustButton.setMinimumSize(new java.awt.Dimension(43, 20));
    adjustButton.setPreferredSize(new java.awt.Dimension(51, 20));
    adjustButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    adjustButton.setOpaque(false);
    adjustButton.setBorderPainted(false);
    adjustButton.setFocusPainted(false);
    adjustButton.setRolloverEnabled(true);
    adjustButton.setBackground(new java.awt.Color(0, 0, 102));
    adjustButton.setForeground(new java.awt.Color(255, 255, 255));
    adjustButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    adjustButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    adjustButton.addActionListener(this::adjustButtonActionPerformed);
    buttonsPanel.add(adjustButton);

    printReportButton.setBackground(new java.awt.Color(0, 0, 102));
    printReportButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    printReportButton.setForeground(new java.awt.Color(255, 255, 255));
    printReportButton.setText("Print Report");
    printReportButton.setBorder(null);
    printReportButton.setPreferredSize(new java.awt.Dimension(51, 20));
    printReportButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    printReportButton.setOpaque(false);
    printReportButton.setBorderPainted(false);
    printReportButton.setFocusPainted(false);
    printReportButton.setRolloverEnabled(true);
    printReportButton.setBackground(new java.awt.Color(0, 0, 102));
    printReportButton.setForeground(new java.awt.Color(255, 255, 255));
    printReportButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    printReportButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    printReportButton.addActionListener(this::printReportButtonActionPerformed);
    buttonsPanel.add(printReportButton);

    clearButton.setBackground(new java.awt.Color(0, 0, 102));
    clearButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    clearButton.setForeground(new java.awt.Color(255, 255, 255));
    clearButton.setText("Clear");
    clearButton.setBorder(null);
    clearButton.setPreferredSize(new java.awt.Dimension(51, 20));
    clearButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color bg = b.getBackground();
            if (b.getModel().isRollover()) {
                bg = new java.awt.Color(Math.min(255, bg.getRed() + 30), Math.min(255, bg.getGreen() + 30), Math.min(255, bg.getBlue() + 30));
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    clearButton.setOpaque(false);
    clearButton.setBorderPainted(false);
    clearButton.setFocusPainted(false);
    clearButton.setRolloverEnabled(true);
    clearButton.setBackground(new java.awt.Color(0, 0, 102));
    clearButton.setForeground(new java.awt.Color(255, 255, 255));
    clearButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    clearButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    clearButton.addActionListener(this::clearButtonActionPerformed);
    buttonsPanel.add(clearButton);

    searchTextField.setBackground(new java.awt.Color(255, 255, 255));
    searchTextField.setFont(new java.awt.Font("Segoe UI", 0, 16)); // NOI18N
    searchTextField.setForeground(new java.awt.Color(150, 150, 165));
    searchTextField.setText("Search by product name or barcode");
    searchTextField.setBorder(null);
    searchTextField.setOpaque(false);
    searchTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
        new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(200, 200, 200));
                g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                g2.dispose();
            }
        },
        javax.swing.BorderFactory.createEmptyBorder(4, 12, 4, 12)));
searchTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        searchTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        searchTextFieldFocusLost(evt);
    }
    });
    searchTextField.addActionListener(this::searchTextFieldActionPerformed);

    categoryLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    categoryLabel.setForeground(new java.awt.Color(0, 0, 0));
    categoryLabel.setText("Category");

    categoryComboBox.setBackground(new java.awt.Color(255, 255, 255));
    categoryComboBox.setFont(new java.awt.Font("Segoe UI", 2, 12)); // NOI18N
    categoryComboBox.setForeground(new java.awt.Color(0, 0, 102));
    categoryComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select Category", "Textbooks & Academic Books", "Stationery", "Notebooks & Registers", "Books", "Art & Craft Supplies", "Bags", " " }));
    categoryComboBox.setBorder(null);
    categoryComboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
        @Override
        protected javax.swing.JButton createArrowButton() {
            javax.swing.JButton b = new javax.swing.JButton() {
                @Override
                public void paint(java.awt.Graphics g) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new java.awt.Color(0, 0, 102));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 3, cy - 3, cy + 3}, 3);
                    g2.dispose();
                }
            };
            b.setBorder(null);
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            return b;
        }
    });
    categoryComboBox.setBackground(java.awt.Color.WHITE);
    categoryComboBox.setBorder(javax.swing.BorderFactory.createCompoundBorder(
        new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(200, 200, 200));
                g2.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                g2.dispose();
            }
        },
        javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 4)));
categoryComboBox.addActionListener(this::categoryComboBoxActionPerformed);

Table.setBackground(new java.awt.Color(255, 255, 255));
Table.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));
Table.setForeground(new java.awt.Color(0, 0, 0));
Table.setModel(new javax.swing.table.DefaultTableModel(
    new Object [][] {

    },
    new String [] {
        "Product ID", "Barcode", "Product Name", "Category", "Current Stock", "MIn Threshold", "Unit Cost", "Total Value", "Status"
    }
    ));
    Table.setRowHeight(23);
    Table.setSelectionBackground(new java.awt.Color(232, 168, 56));
    Table.setSelectionForeground(new java.awt.Color(0, 0, 102));
    Table.setShowGrid(true);
    Table.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
        {
            setOpaque(true);
        }
        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, f, r, c);
            setBackground(new java.awt.Color(0, 0, 102));   // header ka color (dark navy)
            setForeground(java.awt.Color.WHITE);            // text ka color
            setFont(getFont().deriveFont(java.awt.Font.BOLD));
            setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8));
            return this;
        }
    });
    Table.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseClicked(java.awt.event.MouseEvent evt) {
            TableMouseClicked(evt);
        }
    });
    jScrollPane1.setViewportView(Table);

    javax.swing.GroupLayout MainPanelLayout = new javax.swing.GroupLayout(MainPanel);
    MainPanel.setLayout(MainPanelLayout);
    MainPanelLayout.setHorizontalGroup(
        MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MainPanelLayout.createSequentialGroup()
            .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                .addComponent(buttonsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, MainPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(searchTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 591, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(32, 32, 32)
                    .addComponent(categoryLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(categoryComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 158, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(0, 0, Short.MAX_VALUE))
                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, MainPanelLayout.createSequentialGroup()
                    .addGap(6, 6, 6)
                    .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(Panel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 1193, Short.MAX_VALUE)
                        .addComponent(stockAdjustmentPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, MainPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(jScrollPane1)))
            .addContainerGap())
        .addComponent(headingPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );
    MainPanelLayout.setVerticalGroup(
        MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(MainPanelLayout.createSequentialGroup()
            .addComponent(headingPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(Panel, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(stockAdjustmentPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(buttonsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(categoryLabel)
                    .addComponent(categoryComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addComponent(searchTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 261, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap(25, Short.MAX_VALUE))
    );

    jScrollPane2.setViewportView(MainPanel);

    getContentPane().add(jScrollPane2, java.awt.BorderLayout.CENTER);

    pack();
    }// </editor-fold>//GEN-END:initComponents

    private void quantityTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quantityTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_quantityTextFieldActionPerformed

    private void supplierTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_supplierTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_supplierTextFieldActionPerformed

    private void searchTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_searchTextFieldActionPerformed
              applyInventoryFilters();
    }//GEN-LAST:event_searchTextFieldActionPerformed

    private void notesTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_notesTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_notesTextFieldActionPerformed

    private void restockButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_restockButtonActionPerformed
            actionComboBox.setSelectedItem("Restock");
    processInventoryChange("Restock");
    }//GEN-LAST:event_restockButtonActionPerformed

    private void adjustButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_adjustButtonActionPerformed
    String actionType = actionComboBox.getSelectedItem().toString();
     if ("Restock".equalsIgnoreCase(actionType)) {
         javax.swing.JOptionPane.showMessageDialog(this,"For restocking, please use the Restock button.","Select Correct Button",javax.swing.JOptionPane.WARNING_MESSAGE);
         return;
     }
     processInventoryChange(actionType);

    }//GEN-LAST:event_adjustButtonActionPerformed

    private void clearButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearButtonActionPerformed
        clearAdjustmentFields();
    }//GEN-LAST:event_clearButtonActionPerformed

    private void printReportButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_printReportButtonActionPerformed
       try {
        boolean printed = Table.print(JTable.PrintMode.FIT_WIDTH,
            new MessageFormat("Al-Badr Book Depot - Inventory Report"),new MessageFormat("Page {0}"));
        if (printed) {
            javax.swing.JOptionPane.showMessageDialog(this,"Inventory report sent to printer successfully.");
        }
    } catch (PrinterException e) {
        javax.swing.JOptionPane.showMessageDialog(this, "Could not print report:\n" + e.getMessage(),"Print Error",javax.swing.JOptionPane.ERROR_MESSAGE);}
    }//GEN-LAST:event_printReportButtonActionPerformed

    private void categoryComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_categoryComboBoxActionPerformed
        applyInventoryFilters();
    }//GEN-LAST:event_categoryComboBoxActionPerformed

    private void TableMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TableMouseClicked
        int selectedRow = Table.getSelectedRow();
        if (selectedRow == -1) {
            return;
        }
        productTextField.setText(String.valueOf(Table.getValueAt(selectedRow, 0)));
        quantityTextField.setText("");
        supplierTextField.setText("");
        notesTextField.setText("");
        quantityTextField.requestFocus();
    }//GEN-LAST:event_TableMouseClicked

    private void actionComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_actionComboBoxActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_actionComboBoxActionPerformed

    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        new DashboardFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_backButtonActionPerformed

    private void barcodeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_barcodeButtonActionPerformed
        CameraBarcodeScanner scanner =new CameraBarcodeScanner(this, barcode -> {
            String scannedBarcode = barcode.trim();
            // Product/Barcode field mein scanned barcode show karega
            productTextField.setText(scannedBarcode);
            // Neeche table mein usi product ko search karega
            searchTextField.setText(scannedBarcode);
            applyInventoryFilters();
            if (Table.getRowCount() > 0) {
                Table.setRowSelectionInterval(0, 0);
                javax.swing.JOptionPane.showMessageDialog(this,"Barcode detected: " + scannedBarcode+ "\nProduct is ready for stock adjustment.","Product Found",javax.swing.JOptionPane.INFORMATION_MESSAGE);
                quantityTextField.requestFocus();
            } else {
                javax.swing.JOptionPane.showMessageDialog(this,"This barcode is not registered in inventory.\n"+ "Add the product from Product Management first.", "Product Not Found",javax.swing.JOptionPane.WARNING_MESSAGE);
            }});
        scanner.setVisible(true);
    }//GEN-LAST:event_barcodeButtonActionPerformed

    private void btnUndoLastAdjustmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUndoLastAdjustmentActionPerformed
        if (inventoryManager.getStockStackSize() == 0) {
            javax.swing.JOptionPane.showMessageDialog(this,"No inventory action is available to undo.","Stack Empty",javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String lastAction =inventoryManager.getLastStockActionDescription();
        int choice = javax.swing.JOptionPane.showConfirmDialog(
                this,"Undo the latest inventory action?\n\n"+ lastAction,"Confirm Undo",
                javax.swing.JOptionPane.YES_NO_OPTION,javax.swing.JOptionPane.WARNING_MESSAGE);
        if (choice != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String message = inventoryManager.undoLastStockAction();
            loadInventoryData();
            clearAdjustmentFields();
            javax.swing.JOptionPane.showMessageDialog(this,message,"Undo Successful",javax.swing.JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this,e.getMessage(),"Undo Failed",javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btnUndoLastAdjustmentActionPerformed

    private void btnRedoLastAdjustmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRedoLastAdjustmentActionPerformed
        if (inventoryManager.getRedoStackSize() == 0) {
            javax.swing.JOptionPane.showMessageDialog(this,"No inventory action is available to redo.","Redo Stack Empty",javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String lastRedoAction =inventoryManager.getLastRedoActionDescription();
        int choice = javax.swing.JOptionPane.showConfirmDialog(this,"Redo the latest undone inventory action?\n\n"+ lastRedoAction, "Confirm Redo",
                javax.swing.JOptionPane.YES_NO_OPTION, javax.swing.JOptionPane.QUESTION_MESSAGE);
        if (choice != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String message = inventoryManager.redoLastStockAction();
            loadInventoryData();
            clearAdjustmentFields();
            javax.swing.JOptionPane.showMessageDialog(this,message,"Redo Successful",javax.swing.JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this,e.getMessage(), "Redo Failed", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btnRedoLastAdjustmentActionPerformed

    private void searchTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_searchTextFieldFocusGained
                if (searchTextField.getText().equals("Search by product name or barcode")) {
            searchTextField.setText("");
            searchTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_searchTextFieldFocusGained

    private void searchTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_searchTextFieldFocusLost
            if (searchTextField.getText().isEmpty()) {
        searchTextField.setText("Search by product name or barcode");
        searchTextField.setForeground(new java.awt.Color(150, 150, 165));
        }        
    }//GEN-LAST:event_searchTextFieldFocusLost

    private void notesTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_notesTextFieldFocusGained
                       if (notesTextField.getText().equals("(Optional)")) {
            notesTextField.setText("");
           notesTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_notesTextFieldFocusGained

    private void notesTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_notesTextFieldFocusLost
                    if (notesTextField.getText().isEmpty()) {
        notesTextField.setText("(Optional)");
        notesTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_notesTextFieldFocusLost

    private void backButtonMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_backButtonMouseEntered
        backButton.setContentAreaFilled(true);
        backButton.setBackground(new java.awt.Color(25, 45, 140)); // Header se thora light blue
    }//GEN-LAST:event_backButtonMouseEntered

    private void backButtonMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_backButtonMouseExited
        backButton.setContentAreaFilled(false);
    }//GEN-LAST:event_backButtonMouseExited

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new InventoryFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel MainPanel;
    private javax.swing.JPanel Panel;
    private javax.swing.JTable Table;
    private javax.swing.JComboBox<String> actionComboBox;
    private javax.swing.JLabel actionLabel;
    private javax.swing.JButton adjustButton;
    private javax.swing.JButton backButton;
    private javax.swing.JLabel badrLabel;
    private javax.swing.JButton barcodeButton;
    private javax.swing.JLabel barcodeLabel;
    private javax.swing.JButton btnRedoLastAdjustment;
    private javax.swing.JButton btnUndoLastAdjustment;
    private javax.swing.JPanel buttonsPanel;
    private javax.swing.JComboBox<String> categoryComboBox;
    private javax.swing.JLabel categoryLabel;
    private javax.swing.JButton clearButton;
    private javax.swing.JPanel headingPanel;
    private javax.swing.JLabel inventoryLabel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JPanel lowStockPanel;
    private javax.swing.JLabel notesLabel;
    private javax.swing.JTextField notesTextField;
    private javax.swing.JButton printReportButton;
    private javax.swing.JLabel productLabel;
    private javax.swing.JTextField productTextField;
    private javax.swing.JLabel quantityLabel;
    private javax.swing.JTextField quantityTextField;
    private javax.swing.JLabel redoLabel;
    private javax.swing.JButton restockButton;
    private javax.swing.JTextField searchTextField;
    private javax.swing.JPanel stockAdjustmentPanel;
    private javax.swing.JLabel supplierLabel;
    private javax.swing.JTextField supplierTextField;
    private javax.swing.JPanel totalItemsPanel;
    private javax.swing.JPanel totalStockUnitPanel;
    private javax.swing.JPanel totalValuesPanel;
    private javax.swing.JLabel undoLabel;
    // End of variables declaration//GEN-END:variables
}
