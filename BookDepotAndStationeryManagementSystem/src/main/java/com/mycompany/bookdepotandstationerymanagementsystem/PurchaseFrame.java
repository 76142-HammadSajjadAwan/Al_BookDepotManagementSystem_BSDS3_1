/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotbackend.CameraBarcodeScanner;
import com.mycompany.bookdepotbackend.StylishHeaderHelper;
import com.mycompany.bookdepotbackend.Product;
import com.mycompany.bookdepotbackend.ProductManager;
import com.mycompany.bookdepotbackend.PurchaseItem;
import com.mycompany.bookdepotbackend.PurchaseManager;
import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import com.mycompany.bookdepotbackend.ReceiptPrinter;
/*
 *
 * @author Hammad Sajjad Awan
 */
public class PurchaseFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(PurchaseFrame.class.getName());
    private final ProductManager productManager = new ProductManager();
    private final PurchaseManager purchaseManager = new PurchaseManager();
    /**
     * Creates new form PurchaseFrame
     */
    public PurchaseFrame() {
        initComponents();
         StylishHeaderHelper.applyToPanel(headingPanel);
        refreshPurchaseCart();
        this.setExtendedState(javax.swing.JFrame.MAXIMIZED_BOTH);
        getContentPane().removeAll();
        getContentPane().setBackground(mainPanel.getBackground());
        getContentPane().setLayout(new java.awt.BorderLayout());
        javax.swing.JScrollPane pageScroll = new javax.swing.JScrollPane(mainPanel);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(mainPanel.getBackground());
        pageScroll.getVerticalScrollBar().setUnitIncrement(24);
        getContentPane().add(pageScroll, java.awt.BorderLayout.CENTER);
        Table.setDefaultEditor(Object.class, null);

        // Fast Enter-Key Navigation for 100-item entry
        productBarcodeTextField.addActionListener(e -> quantityTextField.requestFocus());
        quantityTextField.addActionListener(e -> unitCostTextField.requestFocus());
        unitCostTextField.addActionListener(e -> addPurchaseItem());
    }
    
    private String getCleanSupplierName() {
        String s = supplierNameTextField.getText().trim();
        return s.equals("Enter Supplier Name") ? "" : s;
    }

    private String getCleanInvoiceNumber() {
        String inv = InvoiceTextField.getText().trim();
        return inv.equals("e.g. INV-001") ? "" : inv;
    }

    private String getCleanAmountPaid() {
        String amt = amountPaidTextField.getText().trim();
        return amt.equals("Enter Amount Rs.") ? "" : amt;
    }
   
    private String getCleanUnitCost() {
        String cost = unitCostTextField.getText().trim();
        return cost.equalsIgnoreCase("Rs.") ? "" : cost;
    }
    
    private void updateHeaderLockState() {
        boolean hasItems = !purchaseManager.isCartEmpty();
        supplierNameTextField.setEditable(!hasItems);
        InvoiceTextField.setEditable(!hasItems);
        java.awt.Color bg = hasItems ? new java.awt.Color(240, 244, 250) : java.awt.Color.WHITE;
        supplierNameTextField.setBackground(bg);
        InvoiceTextField.setBackground(bg);
        purchaseSummaryLabel.setText("Purchase Summary");
    }
    
    private void clearPurchaseForm() {
        purchaseManager.clearCart();
        supplierNameTextField.setText("Enter Supplier Name");
        supplierNameTextField.setForeground(new java.awt.Color(150, 150, 165));
        InvoiceTextField.setText("e.g. INV-001");
        InvoiceTextField.setForeground(new java.awt.Color(150, 150, 165));
        productBarcodeTextField.setText("");
        quantityTextField.setText("");
        unitCostTextField.setText("");
        amountPaidTextField.setText("Enter Amount Rs.");
        amountPaidTextField.setForeground(new java.awt.Color(150, 150, 165));
        paymentComboBox.setSelectedIndex(0);
        Table.clearSelection();
        refreshPurchaseCart();
        supplierNameTextField.requestFocus();
    }

    private boolean addPurchaseItem() {
        String supplierName = getCleanSupplierName();
        String invoiceNumber = getCleanInvoiceNumber();
        String barcode = productBarcodeTextField.getText().trim();
        String quantityText = quantityTextField.getText().trim();
        String unitCostText = getCleanUnitCost();

        if (supplierName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Supplier Name first.", "Supplier Required", JOptionPane.WARNING_MESSAGE);
            supplierNameTextField.requestFocus();
            return false;
        }
        if (invoiceNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Invoice Number first.\nAll products added now will be saved under this single invoice.", "Invoice Number Required", JOptionPane.WARNING_MESSAGE);
            InvoiceTextField.requestFocus();
            return false;
        }
        try {
            if (purchaseManager.isCartEmpty()) {
                purchaseManager.validateInvoiceHeader(supplierName, invoiceNumber);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid Invoice Header", JOptionPane.WARNING_MESSAGE);
            InvoiceTextField.requestFocus();
            return false;
        }

        if (barcode.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Product Barcode.", "Barcode Required", JOptionPane.WARNING_MESSAGE);
            productBarcodeTextField.requestFocus();
            return false;
        }
        if (!barcode.matches("[A-Za-z0-9][A-Za-z0-9 -]{2,28}[A-Za-z0-9]")) {
            JOptionPane.showMessageDialog(this, "Barcode must contain 4 to 30 letters, " + "numbers, spaces or hyphens.\n"
                    + "Barcode cannot start or end with a space.", "Invalid Barcode", JOptionPane.WARNING_MESSAGE);
            productBarcodeTextField.requestFocus();
            return false;
        }
        if (quantityText.isEmpty() || unitCostText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Quantity and Unit Cost are required.", "Missing Details", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try {
            int quantity = Integer.parseInt(quantityText);
            BigDecimal unitCost = new BigDecimal(unitCostText);
            if (quantity <= 0) {
                JOptionPane.showMessageDialog(this, "Quantity must be greater than zero.", "Invalid Quantity", JOptionPane.WARNING_MESSAGE);
                quantityTextField.requestFocus();
                return false;
            }
            if (unitCost.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Unit Cost must be greater than zero.", "Invalid Unit Cost", JOptionPane.WARNING_MESSAGE);
                unitCostTextField.requestFocus();
                return false;
            }

            Product product = productManager.findByBarcode(barcode);
            if (product == null) {
                int regChoice = JOptionPane.showConfirmDialog(
                        this,
                        "Barcode \"" + barcode + "\" is not registered yet.\n"
                        + "Do you want to register this new product now and add it to the current invoice?",
                        "New Product Detected",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE);
                if (regChoice != JOptionPane.YES_OPTION) {
                    return false;
                }
                product = quickRegisterNewProduct(barcode, unitCost);
                if (product == null) {
                    return false;
                }
            }

            purchaseManager.addToCart(product, quantity, unitCost);
            productBarcodeTextField.setText("");
            quantityTextField.setText("");
            unitCostTextField.setText("Rs.");
            unitCostTextField.setForeground(new java.awt.Color(150, 150, 165));
            refreshPurchaseCart();
            productBarcodeTextField.requestFocus();
            return true;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Quantity must be a whole number and " + "Unit Cost must be numeric.\n" + "Example: Quantity 10, Unit Cost 25.50", "Invalid Format", JOptionPane.WARNING_MESSAGE);
            return false;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Purchase Validation Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }
        private Product quickRegisterNewProduct(String barcode, BigDecimal purchaseUnitCost) {
        javax.swing.JTextField barcodeField = new javax.swing.JTextField(barcode);
        barcodeField.setEditable(false);
        barcodeField.setBackground(new java.awt.Color(240, 244, 250));

        javax.swing.JTextField nameField = new javax.swing.JTextField();
        String[] categories = {
            "Stationery", "Books", "Notebooks & Registers",
            "Pens & Pencils", "Art & Craft", "Office Supplies", "Other"
        };
        javax.swing.JComboBox<String> categoryBox = new javax.swing.JComboBox<>(categories);
        categoryBox.setEditable(true);

        javax.swing.JTextField brandField = new javax.swing.JTextField();
        javax.swing.JTextField salePriceField = new javax.swing.JTextField();
        javax.swing.JTextField reorderField = new javax.swing.JTextField("5");

        javax.swing.JPanel panel = new javax.swing.JPanel(new java.awt.GridLayout(0, 2, 10, 8));
        panel.add(new javax.swing.JLabel("Barcode:"));
        panel.add(barcodeField);
        panel.add(new javax.swing.JLabel("Product Name *:"));
        panel.add(nameField);
        panel.add(new javax.swing.JLabel("Category *:"));
        panel.add(categoryBox);
        panel.add(new javax.swing.JLabel("Brand / Publisher:"));
        panel.add(brandField);
        panel.add(new javax.swing.JLabel("Sale Price (Rs.) *:"));
        panel.add(salePriceField);
        panel.add(new javax.swing.JLabel("Low Stock Reorder Level:"));
        panel.add(reorderField);

        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    this,
                    panel,
                    "Quick Register New Product",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return null;
            }

            String name = nameField.getText().trim();
            String category = categoryBox.getSelectedItem() == null
                    ? "" : String.valueOf(categoryBox.getSelectedItem()).trim();
            String brand = brandField.getText().trim();
            String salePriceText = salePriceField.getText().trim();
            String reorderText = reorderField.getText().trim();

            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Product Name is required.", "Missing Name", JOptionPane.WARNING_MESSAGE);
                nameField.requestFocus();
                continue;
            }
            if (category.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Category is required.", "Missing Category", JOptionPane.WARNING_MESSAGE);
                categoryBox.requestFocus();
                continue;
            }
            if (salePriceText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Sale Price is required.", "Missing Sale Price", JOptionPane.WARNING_MESSAGE);
                salePriceField.requestFocus();
                continue;
            }

            try {
                BigDecimal salePrice = new BigDecimal(salePriceText);
                int reorderLevel = reorderText.isEmpty() ? 5 : Integer.parseInt(reorderText);
                if (salePrice.compareTo(BigDecimal.ZERO) <= 0) {
                    JOptionPane.showMessageDialog(this, "Sale Price must be greater than zero.", "Invalid Sale Price", JOptionPane.WARNING_MESSAGE);
                    salePriceField.requestFocus();
                    continue;
                }
                if (reorderLevel < 0) {
                    JOptionPane.showMessageDialog(this, "Reorder Level cannot be negative.", "Invalid Reorder Level", JOptionPane.WARNING_MESSAGE);
                    reorderField.requestFocus();
                    continue;
                }
                if (purchaseUnitCost != null && salePrice.compareTo(purchaseUnitCost) < 0) {
                    int confirmLoss = JOptionPane.showConfirmDialog(
                            this,
                            "Sale Price (Rs. " + salePrice + ") is less than Purchase Cost (Rs. " + purchaseUnitCost + ").\nSave anyway?",
                            "Low Sale Price Warning",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE);
                    if (confirmLoss != JOptionPane.YES_OPTION) {
                        salePriceField.requestFocus();
                        continue;
                    }
                }

                BigDecimal initialCost = purchaseUnitCost != null ? purchaseUnitCost : BigDecimal.ZERO;
                // Opening stock 0 rakha gaya hai taake Save Stock par purchase quantity sirf ek baar add ho
                productManager.addNewProduct(
                        barcode, name, category, brand,
                        0, initialCost, salePrice, reorderLevel);

                Product created = productManager.findByBarcode(barcode);
                if (created != null) {
                    JOptionPane.showMessageDialog(
                            this,
                            "New product registered (" + created.getProductId() + " - " + created.getName() + ").",
                            "Product Registered",
                            JOptionPane.INFORMATION_MESSAGE);
                }
                return created;
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Sale Price must be numeric (e.g. 150 or 150.50) and Reorder Level must be a whole number.",
                        "Invalid Number",
                        JOptionPane.WARNING_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Could Not Register Product", JOptionPane.ERROR_MESSAGE);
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

        jLabel1 = new javax.swing.JLabel();
        mainPanel = new javax.swing.JPanel();
        headingPanel = new javax.swing.JPanel();
        badrLabel = new javax.swing.JLabel();
        salesLabel = new javax.swing.JLabel();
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
        purchaseSummaryPanel = (new javax.swing.JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
                g2.setColor(new java.awt.Color(210, 210, 210));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        purchaseSummaryLabel = new javax.swing.JLabel();
        totalItemsLabel = new javax.swing.JLabel();
        subtotalLabel = new javax.swing.JLabel();
        amountPaidLabel = new javax.swing.JLabel();
        itemsLabel = new javax.swing.JLabel();
        subTotalLabel = new javax.swing.JLabel();
        amountPaidTextField = new javax.swing.JTextField();
        saveButton = new javax.swing.JButton();
        paymentComboBox = new javax.swing.JComboBox<>();
        clearPurchaseButton = new javax.swing.JButton();
        jSeparator1 = new javax.swing.JSeparator();
        jSeparator2 = new javax.swing.JSeparator();
        jPanel1 = (new javax.swing.JPanel() {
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
        grandTotalLabel = new javax.swing.JLabel();
        grandTotalLabel1 = new javax.swing.JLabel();
        paymentLabel = new javax.swing.JLabel();
        inventoryPanel = (new javax.swing.JPanel() {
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
        supplierNameLabel = new javax.swing.JLabel();
        supplierNameTextField = new javax.swing.JTextField();
        InvoiceLabel = new javax.swing.JLabel();
        InvoiceTextField = new javax.swing.JTextField();
        quantityLabel = new javax.swing.JLabel();
        quantityTextField = new javax.swing.JTextField();
        unitCostLabel = new javax.swing.JLabel();
        unitCostTextField = new javax.swing.JTextField();
        productBarcodeLabel = new javax.swing.JLabel();
        productBarcodeTextField = new javax.swing.JTextField();
        scanButton = new javax.swing.JButton();
        addToPurchaseButton = new javax.swing.JButton();
        removeButton = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        Table = new javax.swing.JTable();

        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("AL-BADR BOOK DEPOT");

        mainPanel.setBackground(new java.awt.Color(245, 242, 232));

        headingPanel.setBackground(new java.awt.Color(0, 0, 102));
        headingPanel.setPreferredSize(new java.awt.Dimension(320, 74));

        badrLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        badrLabel.setForeground(new java.awt.Color(255, 255, 255));
        badrLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        badrLabel.setText("AL-BADR BOOK DEPOT");

        salesLabel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        salesLabel.setForeground(new java.awt.Color(232, 168, 56));
        salesLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        salesLabel.setText("Purchases and Suppliers Orders");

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
                    .addComponent(salesLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(badrLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        headingPanelLayout.setVerticalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(badrLabel)
                    .addComponent(backButton, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(salesLabel)
                .addContainerGap(21, Short.MAX_VALUE))
        );

        // Code of sub-components - not shown here
        purchaseSummaryPanel.setBackground(new java.awt.Color(255, 255, 255));
        purchaseSummaryPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        purchaseSummaryPanel.setOpaque(false);

        purchaseSummaryLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        purchaseSummaryLabel.setForeground(new java.awt.Color(0, 0, 102));
        purchaseSummaryLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        purchaseSummaryLabel.setText("Purchase Summary");

        totalItemsLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        totalItemsLabel.setForeground(new java.awt.Color(85, 85, 85));
        totalItemsLabel.setText("Total Items");

        subtotalLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        subtotalLabel.setForeground(new java.awt.Color(85, 85, 85));
        subtotalLabel.setText("Subtotal");

        amountPaidLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        amountPaidLabel.setForeground(new java.awt.Color(0, 0, 102));
        amountPaidLabel.setText("Amount Paid");

        itemsLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        itemsLabel.setForeground(new java.awt.Color(0, 0, 0));
        itemsLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        itemsLabel.setText("0");

        subTotalLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        subTotalLabel.setForeground(new java.awt.Color(0, 0, 0));
        subTotalLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        subTotalLabel.setText("Rs. 0");

        amountPaidTextField.setBackground(new java.awt.Color(255, 255, 255));
        amountPaidTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        amountPaidTextField.setForeground(new java.awt.Color(150, 150, 165));
        amountPaidTextField.setText("Enter Amount Rs.");
        amountPaidTextField.setBorder(null);
        amountPaidTextField.setOpaque(false);
        amountPaidTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
    amountPaidTextField.addFocusListener(new java.awt.event.FocusAdapter() {
        public void focusGained(java.awt.event.FocusEvent evt) {
            amountPaidTextFieldFocusGained(evt);
        }
        public void focusLost(java.awt.event.FocusEvent evt) {
            amountPaidTextFieldFocusLost(evt);
        }
    });

    saveButton.setBackground(new java.awt.Color(0, 0, 102));
    saveButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    saveButton.setForeground(new java.awt.Color(255, 255, 255));
    saveButton.setText("Save Stock");
    saveButton.setBorder(null);
    saveButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    saveButton.setOpaque(false);
    saveButton.setBorderPainted(false);
    saveButton.setFocusPainted(false);
    saveButton.setRolloverEnabled(true);
    saveButton.setBackground(new java.awt.Color(0, 0, 102));
    saveButton.setForeground(new java.awt.Color(255, 255, 255));
    saveButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    saveButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    saveButton.addActionListener(this::saveButtonActionPerformed);

    paymentComboBox.setBackground(new java.awt.Color(255, 255, 255));
    paymentComboBox.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
    paymentComboBox.setForeground(new java.awt.Color(0, 0, 0));
    paymentComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Paid", "Partial", "Pending/Credit" }));
    paymentComboBox.setBorder(null);
    paymentComboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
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
    paymentComboBox.setBackground(java.awt.Color.WHITE);
    paymentComboBox.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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

clearPurchaseButton.setBackground(new java.awt.Color(255, 255, 255));
clearPurchaseButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
clearPurchaseButton.setForeground(new java.awt.Color(0, 0, 0));
clearPurchaseButton.setText("Clear Purchase");
clearPurchaseButton.setBorder(null);
clearPurchaseButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
    @Override
    public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
        javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(b.getModel().isRollover() ? new java.awt.Color(235, 238, 250) : java.awt.Color.WHITE);
        g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
        g2.setColor(new java.awt.Color(0, 0, 102));
        g2.setStroke(new java.awt.BasicStroke(1.8f));
        g2.drawRoundRect(1, 1, c.getWidth() - 3, c.getHeight() - 3, 16, 16);
        g2.dispose();
        super.paint(g, c);
    }
    });
    clearPurchaseButton.setOpaque(false);
    clearPurchaseButton.setBorderPainted(false);
    clearPurchaseButton.setContentAreaFilled(false);
    clearPurchaseButton.setFocusPainted(false);
    clearPurchaseButton.setRolloverEnabled(true);
    clearPurchaseButton.setForeground(new java.awt.Color(0, 0, 102));
    clearPurchaseButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    clearPurchaseButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    clearPurchaseButton.addActionListener(this::clearPurchaseButtonActionPerformed);

    jSeparator1.setForeground(new java.awt.Color(238, 238, 238));

    jSeparator2.setForeground(new java.awt.Color(238, 238, 238));

    jPanel1.setBackground(new java.awt.Color(0, 0, 102));
    jPanel1.setOpaque(false);

    grandTotalLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
    grandTotalLabel.setForeground(new java.awt.Color(255, 255, 255));
    grandTotalLabel.setText("Grand Total");

    grandTotalLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    grandTotalLabel1.setForeground(new java.awt.Color(232, 168, 56));
    grandTotalLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    grandTotalLabel1.setText("Rs. 0");

    javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
    jPanel1.setLayout(jPanel1Layout);
    jPanel1Layout.setHorizontalGroup(
        jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanel1Layout.createSequentialGroup()
            .addContainerGap()
            .addComponent(grandTotalLabel)
            .addGap(45, 45, 45)
            .addComponent(grandTotalLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addContainerGap())
    );
    jPanel1Layout.setVerticalGroup(
        jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanel1Layout.createSequentialGroup()
            .addContainerGap()
            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(grandTotalLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(grandTotalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
    );

    paymentLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    paymentLabel.setForeground(new java.awt.Color(0, 0, 102));
    paymentLabel.setText("Payment Status");

    javax.swing.GroupLayout purchaseSummaryPanelLayout = new javax.swing.GroupLayout(purchaseSummaryPanel);
    purchaseSummaryPanel.setLayout(purchaseSummaryPanelLayout);
    purchaseSummaryPanelLayout.setHorizontalGroup(
        purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jSeparator2)
        .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(purchaseSummaryLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, purchaseSummaryPanelLayout.createSequentialGroup()
                    .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(totalItemsLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(subtotalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(itemsLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
                            .addComponent(subTotalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addContainerGap())))
                .addComponent(jSeparator1)
                .addComponent(amountPaidTextField)
                .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
                    .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(paymentComboBox, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
                            .addComponent(saveButton, javax.swing.GroupLayout.PREFERRED_SIZE, 153, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(clearPurchaseButton, javax.swing.GroupLayout.DEFAULT_SIZE, 128, Short.MAX_VALUE))
                        .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
                            .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(paymentLabel)
                                .addComponent(amountPaidLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 102, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(0, 0, Short.MAX_VALUE)))
                    .addContainerGap())))
    );
    purchaseSummaryPanelLayout.setVerticalGroup(
        purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(purchaseSummaryPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(purchaseSummaryLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 66, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(totalItemsLabel)
                .addComponent(itemsLabel))
            .addGap(5, 5, 5)
            .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(3, 3, 3)
            .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(subtotalLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(subTotalLabel))
            .addGap(5, 5, 5)
            .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(paymentLabel)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(paymentComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(3, 3, 3)
            .addComponent(amountPaidLabel)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addComponent(amountPaidTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addGroup(purchaseSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(saveButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(clearPurchaseButton, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
    );

    inventoryPanel.setBackground(new java.awt.Color(255, 255, 255));
    inventoryPanel.setOpaque(false);

    supplierNameLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    supplierNameLabel.setForeground(new java.awt.Color(0, 0, 102));
    supplierNameLabel.setText("Supplier Name");

    supplierNameTextField.setBackground(new java.awt.Color(255, 255, 255));
    supplierNameTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
    supplierNameTextField.setForeground(new java.awt.Color(150, 150, 165));
    supplierNameTextField.setText("Enter Supplier Name");
    supplierNameTextField.setBorder(null);
    supplierNameTextField.setOpaque(false);
    supplierNameTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
supplierNameTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        supplierNameTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        supplierNameTextFieldFocusLost(evt);
    }
    });

    InvoiceLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    InvoiceLabel.setForeground(new java.awt.Color(0, 0, 102));
    InvoiceLabel.setText("Invoice No.");

    InvoiceTextField.setBackground(new java.awt.Color(255, 255, 255));
    InvoiceTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
    InvoiceTextField.setForeground(new java.awt.Color(150, 150, 165));
    InvoiceTextField.setText("e.g. INV-001");
    InvoiceTextField.setBorder(null);
    InvoiceTextField.setOpaque(false);
    InvoiceTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
InvoiceTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        InvoiceTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        InvoiceTextFieldFocusLost(evt);
    }
    });

    quantityLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    quantityLabel.setForeground(new java.awt.Color(0, 0, 102));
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

unitCostLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
unitCostLabel.setForeground(new java.awt.Color(0, 0, 102));
unitCostLabel.setText("Unit Cost");

unitCostTextField.setBackground(new java.awt.Color(255, 255, 255));
unitCostTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
unitCostTextField.setForeground(new java.awt.Color(150, 150, 165));
unitCostTextField.setText("Rs. ");
unitCostTextField.setBorder(null);
unitCostTextField.setOpaque(false);
unitCostTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
    unitCostTextField.addFocusListener(new java.awt.event.FocusAdapter() {
        public void focusGained(java.awt.event.FocusEvent evt) {
            unitCostTextFieldFocusGained(evt);
        }
        public void focusLost(java.awt.event.FocusEvent evt) {
            unitCostTextFieldFocusLost(evt);
        }
    });

    productBarcodeLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    productBarcodeLabel.setForeground(new java.awt.Color(0, 0, 102));
    productBarcodeLabel.setText("Product Barcode");

    productBarcodeTextField.setBackground(new java.awt.Color(255, 255, 255));
    productBarcodeTextField.setForeground(new java.awt.Color(0, 0, 0));
    productBarcodeTextField.setBorder(null);
    productBarcodeTextField.setOpaque(false);
    productBarcodeTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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

scanButton.setBackground(new java.awt.Color(0, 0, 102));
scanButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
scanButton.setForeground(new java.awt.Color(255, 255, 255));
scanButton.setText("Scan");
scanButton.setBorder(null);
scanButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    scanButton.setOpaque(false);
    scanButton.setBorderPainted(false);
    scanButton.setFocusPainted(false);
    scanButton.setRolloverEnabled(true);
    scanButton.setBackground(new java.awt.Color(0, 0, 102));
    scanButton.setForeground(new java.awt.Color(255, 255, 255));
    scanButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    scanButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    scanButton.addActionListener(this::scanButtonActionPerformed);

    addToPurchaseButton.setBackground(new java.awt.Color(0, 0, 102));
    addToPurchaseButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    addToPurchaseButton.setForeground(new java.awt.Color(255, 255, 255));
    addToPurchaseButton.setText("Add to Purchase");
    addToPurchaseButton.setBorder(null);
    addToPurchaseButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    addToPurchaseButton.setOpaque(false);
    addToPurchaseButton.setBorderPainted(false);
    addToPurchaseButton.setFocusPainted(false);
    addToPurchaseButton.setRolloverEnabled(true);
    addToPurchaseButton.setBackground(new java.awt.Color(0, 0, 102));
    addToPurchaseButton.setForeground(new java.awt.Color(255, 255, 255));
    addToPurchaseButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    addToPurchaseButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    addToPurchaseButton.addActionListener(this::addToPurchaseButtonActionPerformed);

    javax.swing.GroupLayout inventoryPanelLayout = new javax.swing.GroupLayout(inventoryPanel);
    inventoryPanel.setLayout(inventoryPanelLayout);
    inventoryPanelLayout.setHorizontalGroup(
        inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(inventoryPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, inventoryPanelLayout.createSequentialGroup()
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(quantityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 102, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(quantityLabel))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(unitCostLabel)
                        .addComponent(unitCostTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(addToPurchaseButton, javax.swing.GroupLayout.PREFERRED_SIZE, 166, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGroup(inventoryPanelLayout.createSequentialGroup()
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(supplierNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(supplierNameTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(inventoryPanelLayout.createSequentialGroup()
                            .addGap(8, 8, 8)
                            .addComponent(InvoiceLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGroup(inventoryPanelLayout.createSequentialGroup()
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(InvoiceTextField)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)))
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(inventoryPanelLayout.createSequentialGroup()
                            .addComponent(productBarcodeTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 179, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(scanButton, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(productBarcodeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 109, javax.swing.GroupLayout.PREFERRED_SIZE))))
            .addGap(96, 96, 96))
    );
    inventoryPanelLayout.setVerticalGroup(
        inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(inventoryPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(supplierNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(InvoiceLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(productBarcodeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGap(4, 4, 4)
            .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(InvoiceTextField, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(supplierNameTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(scanButton, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(productBarcodeTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)))
            .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(inventoryPanelLayout.createSequentialGroup()
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(quantityLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(unitCostLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addGroup(inventoryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(quantityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(unitCostTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addContainerGap(16, Short.MAX_VALUE))
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, inventoryPanelLayout.createSequentialGroup()
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(addToPurchaseButton, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(25, 25, 25))))
    );

    removeButton.setBackground(new java.awt.Color(245, 242, 232));
    removeButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    removeButton.setForeground(new java.awt.Color(0, 0, 0));
    removeButton.setText("Remove Item");
    removeButton.setBorder(null);
    removeButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(b.getModel().isRollover() ? new java.awt.Color(235, 238, 250) : java.awt.Color.WHITE);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.setColor(new java.awt.Color(0, 0, 102));
            g2.setStroke(new java.awt.BasicStroke(1.8f));
            g2.drawRoundRect(1, 1, c.getWidth() - 3, c.getHeight() - 3, 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
    removeButton.setOpaque(false);
    removeButton.setBorderPainted(false);
    removeButton.setContentAreaFilled(false);
    removeButton.setFocusPainted(false);
    removeButton.setRolloverEnabled(true);
    removeButton.setForeground(new java.awt.Color(0, 0, 102));
    removeButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    removeButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    removeButton.addActionListener(this::removeButtonActionPerformed);

    Table.setBackground(new java.awt.Color(255, 255, 255));
    Table.setForeground(new java.awt.Color(0, 0, 0));
    Table.setModel(new javax.swing.table.DefaultTableModel(
        new Object [][] {

        },
        new String [] {
            "Product ID", "Product Name", "Quantity", "Unit Cost", "Total"
        }
    ));
    Table.setRowHeight(23);
    Table.setSelectionBackground(new java.awt.Color(232, 168, 56));
    Table.setSelectionForeground(new java.awt.Color(0, 0, 102));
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
    jScrollPane1.setViewportView(Table);

    javax.swing.GroupLayout mainPanelLayout = new javax.swing.GroupLayout(mainPanel);
    mainPanel.setLayout(mainPanelLayout);
    mainPanelLayout.setHorizontalGroup(
        mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(mainPanelLayout.createSequentialGroup()
            .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(inventoryPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(mainPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(mainPanelLayout.createSequentialGroup()
                            .addGap(0, 0, Short.MAX_VALUE)
                            .addComponent(removeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING))))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(purchaseSummaryPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(23, 23, 23))
        .addComponent(headingPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 1055, Short.MAX_VALUE)
    );
    mainPanelLayout.setVerticalGroup(
        mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(mainPanelLayout.createSequentialGroup()
            .addComponent(headingPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(mainPanelLayout.createSequentialGroup()
                    .addComponent(inventoryPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(removeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addComponent(purchaseSummaryPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGap(15, 15, 15))
    );

    getContentPane().add(mainPanel, java.awt.BorderLayout.CENTER);

    pack();
    }// </editor-fold>//GEN-END:initComponents

    private void removeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_removeButtonActionPerformed
        int selectedRow = Table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this,"Select an item from the purchase table first.","No Item Selected",JOptionPane.WARNING_MESSAGE);
                return;
            }
        String productId = String.valueOf(Table.getValueAt(selectedRow, 0));
        int choice = JOptionPane.showConfirmDialog(this,"Remove this item from the purchase list?","Confirm Remove",
                JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            purchaseManager.removeItemByProductId(productId);
            refreshPurchaseCart();
        }
    }//GEN-LAST:event_removeButtonActionPerformed

    private void addToPurchaseButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addToPurchaseButtonActionPerformed
        addPurchaseItem();
    }//GEN-LAST:event_addToPurchaseButtonActionPerformed

    private void saveButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_saveButtonActionPerformed
       // Agar user ne aakhri item type kiya hai lekin Add nahi dabaya to pehle usay bhi is invoice mein shamil karein
        if (!productBarcodeTextField.getText().trim().isEmpty()
                || !quantityTextField.getText().trim().isEmpty()
                || !getCleanUnitCost().isEmpty()) {
            if (!addPurchaseItem()) {
                return;
            }
        }
        if (purchaseManager.isCartEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one item to the purchase first.", "Purchase List Is Empty", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String supplierName = getCleanSupplierName();
        String invoiceNumber = getCleanInvoiceNumber();
        String paymentStatus = String.valueOf(paymentComboBox.getSelectedItem()).trim();
        if (supplierName.isEmpty() || invoiceNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Supplier Name and Invoice No. are required.", "Missing Details", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!invoiceNumber.matches("[A-Za-z0-9/-]{3,30}")) {
            JOptionPane.showMessageDialog(this, "Enter a valid Invoice Number.\nExample: INV-001", "Invalid Invoice Number", JOptionPane.WARNING_MESSAGE);
            InvoiceTextField.requestFocus();
            return;
        }
        try {
            BigDecimal total = purchaseManager.getTotal();
            BigDecimal amountPaid = BigDecimal.ZERO;
            if ("Paid".equalsIgnoreCase(paymentStatus)) {
                amountPaid = total;
            } else if ("Partial".equalsIgnoreCase(paymentStatus)) {
                String amountText = getCleanAmountPaid();
                if (amountText.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Enter Amount Paid for Partial payment.", "Amount Required", JOptionPane.WARNING_MESSAGE);
                    amountPaidTextField.requestFocus();
                    return;
                }
                amountPaid = new BigDecimal(amountText);
                if (amountPaid.compareTo(BigDecimal.ZERO) <= 0 || amountPaid.compareTo(total) >= 0) {
                    JOptionPane.showMessageDialog(this, "For Partial payment, Amount Paid must be greater than zero and less than total.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            BigDecimal balanceDue = total.subtract(amountPaid);
            int productCount = purchaseManager.getDistinctItemCount();
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Save combined invoice and update stock?\n\n"
                    + "Supplier: " + supplierName + "\n"
                    + "Invoice No.: " + invoiceNumber + "\n"
                    + "Total Products: " + productCount + "\n"
                    + "Grand Total: Rs. " + total + "\n"
                    + "Payment Status: " + paymentStatus + "\n"
                    + "Balance Due: Rs. " + balanceDue,
                    "Confirm Single Invoice Save",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }

            PurchaseItem[] purchasedItems = purchaseManager.getCart();
            int purchaseId = purchaseManager.completePurchase(supplierName, invoiceNumber, paymentStatus, amountPaid);

            String voucher = ReceiptPrinter.createPurchaseVoucher(purchaseId, supplierName, purchasedItems, total);
            String fullVoucher = voucher
                    + "Supplier Invoice: " + invoiceNumber + "\n"
                    + "Payment Status: " + paymentStatus + "\n"
                    + "Amount Paid: Rs. " + amountPaid.setScale(2, java.math.RoundingMode.HALF_UP) + "\n"
                    + "Balance Due: Rs. " + balanceDue.setScale(2, java.math.RoundingMode.HALF_UP);

            ReceiptPrinter.showAndHandleReceipt(
                    this,
                    "Purchase Saved - Voucher #" + purchaseId,
                    "Voucher_P-",
                    purchaseId,
                    fullVoucher);

            clearPurchaseForm();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Amount Paid must be numeric.\nExample: 1000 or 1000.50", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Purchase Could Not Be Saved", JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_saveButtonActionPerformed

    private void clearPurchaseButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearPurchaseButtonActionPerformed
        if (purchaseManager.isCartEmpty() && getCleanSupplierName().isEmpty() && getCleanInvoiceNumber().isEmpty()) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this, "Clear this complete purchase?", "Confirm Clear Purchase", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            clearPurchaseForm();
        }
    }//GEN-LAST:event_clearPurchaseButtonActionPerformed

    private void scanButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_scanButtonActionPerformed
            CameraBarcodeScanner scanner = new CameraBarcodeScanner(this, barcode -> {
            String scannedBarcode = barcode.trim();
            productBarcodeTextField.setText(scannedBarcode);
            try {
                Product product = productManager.findByBarcode(scannedBarcode);
                if (product == null) {
                    int regChoice = JOptionPane.showConfirmDialog(
                            this,
                            "Barcode \"" + scannedBarcode + "\" is not registered yet.\n"
                            + "Register this new product right now?",
                            "New Product Scanned",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.QUESTION_MESSAGE);
                    if (regChoice != JOptionPane.YES_OPTION) {
                        return;
                    }
                    product = quickRegisterNewProduct(scannedBarcode, null);
                    if (product == null) {
                        return;
                    }
                }
                javax.swing.JOptionPane.showMessageDialog(this, "Product ready: " + product.getName() + "\nNow enter Quantity and Unit Cost.",
                        "Product Ready", javax.swing.JOptionPane.INFORMATION_MESSAGE);
                quantityTextField.requestFocus();
            } catch (SQLException e) {
                javax.swing.JOptionPane.showMessageDialog(this, e.getMessage(), "Search Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });
        scanner.setVisible(true);
    }//GEN-LAST:event_scanButtonActionPerformed

    private void supplierNameTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_supplierNameTextFieldFocusGained
                 if (supplierNameTextField.getText().equals("Enter Supplier Name")) {
        supplierNameTextField.setText("");
        supplierNameTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_supplierNameTextFieldFocusGained

    private void supplierNameTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_supplierNameTextFieldFocusLost
               if (supplierNameTextField.getText().isEmpty()) {
       supplierNameTextField.setText("Enter Supplier Name");
       supplierNameTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_supplierNameTextFieldFocusLost

    private void InvoiceTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_InvoiceTextFieldFocusGained
                         if (InvoiceTextField.getText().equals("e.g. INV-001")) {
        InvoiceTextField.setText("");
        InvoiceTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_InvoiceTextFieldFocusGained

    private void InvoiceTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_InvoiceTextFieldFocusLost
                    if (InvoiceTextField.getText().isEmpty()) {
      InvoiceTextField.setText("e.g. INV-001");
      InvoiceTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_InvoiceTextFieldFocusLost

    private void unitCostTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_unitCostTextFieldFocusGained
                if (unitCostTextField.getText().equals("Rs. ")) {
        unitCostTextField.setText("");
       unitCostTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_unitCostTextFieldFocusGained

    private void unitCostTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_unitCostTextFieldFocusLost
                if ( unitCostTextField.getText().isEmpty()) {
       unitCostTextField.setText("Rs. ");
       unitCostTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_unitCostTextFieldFocusLost

    private void amountPaidTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_amountPaidTextFieldFocusGained
                    if ( amountPaidTextField.getText().equals("Enter Amount Rs.")) {
        amountPaidTextField.setText("");
        amountPaidTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_amountPaidTextFieldFocusGained

    private void amountPaidTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_amountPaidTextFieldFocusLost
            if (amountPaidTextField.getText().isEmpty()) {
        amountPaidTextField.setText("Enter Amount Rs.");
        amountPaidTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_amountPaidTextFieldFocusLost

    private void backButtonMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_backButtonMouseEntered
        backButton.setContentAreaFilled(true);
        backButton.setBackground(new java.awt.Color(25, 45, 140)); // Header se thora light blue
    }//GEN-LAST:event_backButtonMouseEntered

    private void backButtonMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_backButtonMouseExited
        backButton.setContentAreaFilled(false);
    }//GEN-LAST:event_backButtonMouseExited

    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        new DashboardFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_backButtonActionPerformed
    private void refreshPurchaseCart() {
        DefaultTableModel model = (DefaultTableModel) Table.getModel();
        model.setRowCount(0);
        PurchaseItem[] items = purchaseManager.getCart();
        int totalUnits = 0;
        for (int i = 0; i < items.length; i++) {
            PurchaseItem item = items[i];
            Product product = item.getProduct();
            totalUnits += item.getQuantity();
            model.addRow(new Object[]{
                product.getProductId(),
                product.getName(),
                item.getQuantity(),
                "Rs. " + item.getUnitCost(),
                "Rs. " + item.getSubtotal()
            });
        }
        BigDecimal total = purchaseManager.getTotal();
        itemsLabel.setText(String.valueOf(totalUnits));
        subTotalLabel.setText("Rs. " + total);
        grandTotalLabel1.setText("Rs. " + total);
        updateHeaderLockState();
    }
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
        java.awt.EventQueue.invokeLater(() -> new PurchaseFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel InvoiceLabel;
    private javax.swing.JTextField InvoiceTextField;
    private javax.swing.JTable Table;
    private javax.swing.JButton addToPurchaseButton;
    private javax.swing.JLabel amountPaidLabel;
    private javax.swing.JTextField amountPaidTextField;
    private javax.swing.JButton backButton;
    private javax.swing.JLabel badrLabel;
    private javax.swing.JButton clearPurchaseButton;
    private javax.swing.JLabel grandTotalLabel;
    private javax.swing.JLabel grandTotalLabel1;
    private javax.swing.JPanel headingPanel;
    private javax.swing.JPanel inventoryPanel;
    private javax.swing.JLabel itemsLabel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JComboBox<String> paymentComboBox;
    private javax.swing.JLabel paymentLabel;
    private javax.swing.JLabel productBarcodeLabel;
    private javax.swing.JTextField productBarcodeTextField;
    private javax.swing.JLabel purchaseSummaryLabel;
    private javax.swing.JPanel purchaseSummaryPanel;
    private javax.swing.JLabel quantityLabel;
    private javax.swing.JTextField quantityTextField;
    private javax.swing.JButton removeButton;
    private javax.swing.JLabel salesLabel;
    private javax.swing.JButton saveButton;
    private javax.swing.JButton scanButton;
    private javax.swing.JLabel subTotalLabel;
    private javax.swing.JLabel subtotalLabel;
    private javax.swing.JLabel supplierNameLabel;
    private javax.swing.JTextField supplierNameTextField;
    private javax.swing.JLabel totalItemsLabel;
    private javax.swing.JLabel unitCostLabel;
    private javax.swing.JTextField unitCostTextField;
    // End of variables declaration//GEN-END:variables
}
