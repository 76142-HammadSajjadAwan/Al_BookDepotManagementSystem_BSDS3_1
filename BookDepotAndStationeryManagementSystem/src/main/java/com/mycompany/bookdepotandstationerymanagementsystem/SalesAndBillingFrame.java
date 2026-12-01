/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotcli.Product;
import com.mycompany.bookdepotcli.ProductManager;
import com.mycompany.bookdepotcli.SaleManager;
import com.mycompany.bookdepotcli.SaleItem;
import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import com.mycompany.bookdepotcli.ReceiptPrinter;
import java.awt.print.PrinterException;

/**
 *
 * @author Hammad Sajjad Awan
 */
public class SalesAndBillingFrame extends javax.swing.JFrame {
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(SalesAndBillingFrame.class.getName());
    private final ProductManager productManager = new ProductManager();
    private final SaleManager saleManager = new SaleManager();
    /**
     * Creates new form SalesAndBillingFrame
     */
    public SalesAndBillingFrame() {
        initComponents();
        refreshCart();
        this.setExtendedState(javax.swing.JFrame.MAXIMIZED_BOTH);
        getContentPane().setBackground(mainPanel.getBackground());
        getContentPane().setLayout(new java.awt.BorderLayout());
        javax.swing.JScrollPane pageScroll = new javax.swing.JScrollPane(mainPanel);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(mainPanel.getBackground());
        pageScroll.getVerticalScrollBar().setUnitIncrement(24);
        getContentPane().add(pageScroll, java.awt.BorderLayout.CENTER);
        Table.setDefaultEditor(Object.class, null);
        cashReceivedTextField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
        public void insertUpdate(javax.swing.event.DocumentEvent e) { updateChangeDue(); }
        public void removeUpdate(javax.swing.event.DocumentEvent e) { updateChangeDue(); }
        public void changedUpdate(javax.swing.event.DocumentEvent e) { updateChangeDue(); }
        });
        discountTextField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
        public void insertUpdate(javax.swing.event.DocumentEvent e) { applyDiscount(); }
        public void removeUpdate(javax.swing.event.DocumentEvent e) { applyDiscount(); }
        public void changedUpdate(javax.swing.event.DocumentEvent e) { applyDiscount(); }
        });
    }
    private void clearSaleForm() {
        saleManager.clearCart();
        productTextField.setText("");
        quantityTextField.setText("");
        cashReceivedTextField.setText("");
        customerNameTextField.setText("");
        customerPhoneTextField.setText("");
        discountTextField.setText("0");
        Table.clearSelection();
        refreshCart();
        productTextField.requestFocus();
    }
    private void addProductToCart() {
        String barcode = productTextField.getText().trim();
        String quantityText = quantityTextField.getText().trim();
        if (barcode.isEmpty()) {
            JOptionPane.showMessageDialog(this,"Please enter or scan the product barcode.","Barcode Required",JOptionPane.WARNING_MESSAGE);
            productTextField.requestFocus();
            return;
        }
        if (!barcode.matches("[A-Za-z0-9][A-Za-z0-9 -]{2,28}[A-Za-z0-9]")) {
            JOptionPane.showMessageDialog(this,"Barcode must contain 4 to 30 letters, "+ "numbers, spaces or hyphens.\n"
                    + "Barcode cannot start or end with a space.","Invalid Barcode",JOptionPane.WARNING_MESSAGE);
            productTextField.requestFocus();
            return;
        }
            if (quantityText.isEmpty()) {
            JOptionPane.showMessageDialog(this,"Please enter product quantity.","Quantity Required",JOptionPane.WARNING_MESSAGE);
            quantityTextField.requestFocus();
            return;
        }
        try {
            int quantity = Integer.parseInt(quantityText);
            if (quantity <= 0) {
                JOptionPane.showMessageDialog(this, "Quantity must be greater than zero.", "Invalid Quantity", JOptionPane.WARNING_MESSAGE);
                quantityTextField.requestFocus();
                return;
            }
            Product product = productManager.findByBarcode(barcode);
            if (product == null) {
                JOptionPane.showMessageDialog(this,"No active product was found with this barcode.","Product Not Found",JOptionPane.WARNING_MESSAGE);
                productTextField.requestFocus();
                return;
            }
            saleManager.addToCart(product, quantity);
            productTextField.setText("");
            quantityTextField.setText("");
            refreshCart();
            productTextField.requestFocus();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,"Quantity must be a whole number.\n"+ "Examples: 1, 2, 10","Invalid Quantity",JOptionPane.WARNING_MESSAGE);
            quantityTextField.requestFocus();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,e.getMessage(),"Sale Validation Error",JOptionPane.WARNING_MESSAGE);
        }
    }
        
    private void updateChangeDue() {
        String cashText = cashReceivedTextField.getText().trim();
        BigDecimal grandTotal = saleManager.getTotal();
        java.awt.Color good = new java.awt.Color(0, 200, 120);
        java.awt.Color bad = new java.awt.Color(200, 40, 60);
        changeDueLabel.setText("Change Due");
        changeDueLabel.setForeground(good);
        changeDueLabel1.setForeground(good);
        changeDueLabel1.setText("Rs. 0.00");
        boolean credit = false;
        if (grandTotal.signum() > 0 && cashText.matches("\\d+(\\.\\d{1,2})?")) {
            BigDecimal difference = new BigDecimal(cashText).subtract(grandTotal);
            if (difference.signum() >= 0) {
                changeDueLabel1.setText("Rs. " + difference.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
            } else {
                credit = true;
                changeDueLabel.setText("Balance Due");
                changeDueLabel.setForeground(bad);
                changeDueLabel1.setForeground(bad);
                changeDueLabel1.setText("Rs. " + difference.negate().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
            }
        }
        showCustomerFields(credit);
    }

    private void showCustomerFields(boolean show) {
        customerNameLabel.setVisible(show);
        customerNameTextField.setVisible(show);
        CustomerPhoneLabel.setVisible(show);
        customerPhoneTextField.setVisible(show);
        if (!show) {
            customerNameTextField.setText("");
            customerPhoneTextField.setText("");
        }
        mainPanel.revalidate();
        mainPanel.repaint();
    }
 
    private void refreshCart() {
        DefaultTableModel model =(DefaultTableModel) Table.getModel();
        model.setRowCount(0);
        SaleItem[] items = saleManager.getCart();
        for (int i = 0; i < items.length; i++) {
            SaleItem item = items[i];
            Product product = item.getProduct();
            model.addRow(new Object[]{product.getProductId(),product.getName(),"Rs. " + product.getUnitPrice(),item.getQuantity(),"Rs. " + item.getLineTotal()});
        }
        updateTotals();
    }

    private void updateTotals() {
        totalLabel.setText("Rs. " + saleManager.getSubtotal());
        grandTotalLabel1.setText("Rs. " + saleManager.getTotal());
        updateChangeDue();
    }

    private void applyDiscount() {
        String text = discountTextField.getText().trim();
        BigDecimal discount = BigDecimal.ZERO;
        if (!text.isEmpty()) {
            if (!text.matches("\\d+(\\.\\d{1,2})?")) {
                return;
            }
            discount = new BigDecimal(text);
        }
        saleManager.setDiscount(discount);
        updateTotals();
    }
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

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
        jScrollPane1 = new javax.swing.JScrollPane();
        Table = new javax.swing.JTable();
        BillingSummaryPanel = (new javax.swing.JPanel() {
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
        summaryLabel = new javax.swing.JLabel();
        subTotalLabel = new javax.swing.JLabel();
        discountLabel = new javax.swing.JLabel();
        totalLabel = new javax.swing.JLabel();
        printButton = new javax.swing.JButton();
        clearSaleButton = new javax.swing.JButton();
        jSeparator1 = new javax.swing.JSeparator();
        jPanel2 = (new javax.swing.JPanel() {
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
        grandTotalLabel1 = new javax.swing.JLabel();
        grandTotalLabel = new javax.swing.JLabel();
        jPanel3 = (new javax.swing.JPanel() {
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
        changeDueLabel = new javax.swing.JLabel();
        changeDueLabel1 = new javax.swing.JLabel();
        customerNameLabel = new javax.swing.JLabel();
        customerNameTextField = new javax.swing.JTextField();
        CustomerPhoneLabel = new javax.swing.JLabel();
        customerPhoneTextField = new javax.swing.JTextField();
        discountTextField = new javax.swing.JTextField();
        cashReceivedTextField = new javax.swing.JTextField();
        cashReceivedLabel = new javax.swing.JLabel();
        removeButton = new javax.swing.JButton();
        clearCartButton = new javax.swing.JButton();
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
        productLabel = new javax.swing.JLabel();
        productTextField = new javax.swing.JTextField();
        quantityLabel = new javax.swing.JLabel();
        scanButton = new javax.swing.JButton();
        quantityTextField = new javax.swing.JTextField();
        addButton = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("AL-BADR BOOK DEPOT");

        mainPanel.setBackground(new java.awt.Color(245, 242, 232));

        headingPanel.setBackground(new java.awt.Color(0, 0, 102));
        headingPanel.setPreferredSize(new java.awt.Dimension(326, 74));

        badrLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        badrLabel.setForeground(new java.awt.Color(255, 255, 255));
        badrLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        badrLabel.setText("AL-BADR BOOK DEPOT");

        salesLabel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        salesLabel.setForeground(new java.awt.Color(232, 168, 56));
        salesLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        salesLabel.setText("Sales And Billing");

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
                .addContainerGap(10, Short.MAX_VALUE))
        );

        Table.setBackground(new java.awt.Color(255, 255, 255));
        Table.setForeground(new java.awt.Color(0, 0, 0));
        Table.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Product ID", "Name", "Price", "Quantity", "Total"
            }
        ));
        Table.setRowHeight(23);
        Table.setSelectionBackground(new java.awt.Color(232, 168, 56));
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

        BillingSummaryPanel.setBackground(new java.awt.Color(255, 255, 255));
        BillingSummaryPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        BillingSummaryPanel.setOpaque(false);

        summaryLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        summaryLabel.setForeground(new java.awt.Color(0, 0, 102));
        summaryLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        summaryLabel.setText("Billing Summary");

        subTotalLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        subTotalLabel.setForeground(new java.awt.Color(85, 85, 85));
        subTotalLabel.setText("SubTotal");

        discountLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        discountLabel.setForeground(new java.awt.Color(85, 85, 85));
        discountLabel.setText("Discount");

        totalLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        totalLabel.setForeground(new java.awt.Color(0, 0, 102));
        totalLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        totalLabel.setText("Rs. 0");

        printButton.setBackground(new java.awt.Color(232, 168, 56));
        printButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        printButton.setForeground(new java.awt.Color(0, 0, 102));
        printButton.setText("Print Bill");
        printButton.setBorder(null);
        printButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        printButton.setOpaque(false);
        printButton.setBorderPainted(false);
        printButton.setFocusPainted(false);
        printButton.setRolloverEnabled(true);
        printButton.setBackground(new java.awt.Color(0, 0, 102));
        printButton.setForeground(new java.awt.Color(255, 255, 255));
        printButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        printButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        printButton.addActionListener(this::printButtonActionPerformed);

        clearSaleButton.setBackground(new java.awt.Color(255, 255, 255));
        clearSaleButton.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        clearSaleButton.setForeground(new java.awt.Color(0, 0, 102));
        clearSaleButton.setText("clear Sale");
        clearSaleButton.setBorder(null);
        clearSaleButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        clearSaleButton.setOpaque(false);
        clearSaleButton.setBorderPainted(false);
        clearSaleButton.setContentAreaFilled(false);
        clearSaleButton.setFocusPainted(false);
        clearSaleButton.setRolloverEnabled(true);
        clearSaleButton.setForeground(new java.awt.Color(0, 0, 102));
        clearSaleButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        clearSaleButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        clearSaleButton.addActionListener(this::clearSaleButtonActionPerformed);

        jSeparator1.setForeground(new java.awt.Color(238, 238, 238));

        jPanel2.setBackground(new java.awt.Color(0, 0, 102));
        jPanel2.setForeground(new java.awt.Color(255, 255, 255));
        jPanel2.setOpaque(false);

        grandTotalLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        grandTotalLabel1.setForeground(new java.awt.Color(232, 168, 56));
        grandTotalLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        grandTotalLabel1.setText("Rs. 0");

        grandTotalLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        grandTotalLabel.setForeground(new java.awt.Color(255, 255, 255));
        grandTotalLabel.setText("Grand Total");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(grandTotalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 133, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(grandTotalLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(11, 11, 11))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(grandTotalLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 35, Short.MAX_VALUE)
                    .addComponent(grandTotalLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        jPanel3.setBackground(new java.awt.Color(217, 242, 230));
        jPanel3.setForeground(new java.awt.Color(255, 255, 255));
        jPanel3.setOpaque(false);

        changeDueLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        changeDueLabel.setForeground(new java.awt.Color(0, 204, 102));
        changeDueLabel.setText("Change Due");

        changeDueLabel1.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        changeDueLabel1.setForeground(new java.awt.Color(0, 204, 153));
        changeDueLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        changeDueLabel1.setText("Rs. 0");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(changeDueLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 93, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(34, 34, 34)
                .addComponent(changeDueLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 69, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(changeDueLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(changeDueLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, 28, Short.MAX_VALUE)
                .addContainerGap())
        );

        customerNameLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        customerNameLabel.setForeground(new java.awt.Color(0, 0, 102));
        customerNameLabel.setText("Customer Name");

        customerNameTextField.setBackground(new java.awt.Color(255, 255, 255));
        customerNameTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        customerNameTextField.setForeground(new java.awt.Color(150, 150, 165));
        customerNameTextField.setText("Enter customer name ");
        customerNameTextField.setBorder(null);
        customerNameTextField.setOpaque(false);
        customerNameTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
    customerNameTextField.addFocusListener(new java.awt.event.FocusAdapter() {
        public void focusGained(java.awt.event.FocusEvent evt) {
            customerNameTextFieldFocusGained(evt);
        }
        public void focusLost(java.awt.event.FocusEvent evt) {
            customerNameTextFieldFocusLost(evt);
        }
    });
    customerNameTextField.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseClicked(java.awt.event.MouseEvent evt) {
            customerNameTextFieldMouseClicked(evt);
        }
    });
    customerNameTextField.addActionListener(this::customerNameTextFieldActionPerformed);

    CustomerPhoneLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
    CustomerPhoneLabel.setForeground(new java.awt.Color(0, 0, 102));
    CustomerPhoneLabel.setText("Customer Phone No.");

    customerPhoneTextField.setBackground(new java.awt.Color(255, 255, 255));
    customerPhoneTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
    customerPhoneTextField.setForeground(new java.awt.Color(150, 150, 165));
    customerPhoneTextField.setText("Enter customer phone number");
    customerPhoneTextField.setBorder(null);
    customerPhoneTextField.setOpaque(false);
    customerPhoneTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
customerPhoneTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        customerPhoneTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        customerPhoneTextFieldFocusLost(evt);
    }
    });
    customerPhoneTextField.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseClicked(java.awt.event.MouseEvent evt) {
            customerPhoneTextFieldMouseClicked(evt);
        }
    });
    customerPhoneTextField.addActionListener(this::customerPhoneTextFieldActionPerformed);

    discountTextField.setBackground(new java.awt.Color(255, 255, 255));
    discountTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
    discountTextField.setForeground(new java.awt.Color(150, 150, 165));
    discountTextField.setText("Enter discount amount");
    discountTextField.setBorder(null);
    discountTextField.setOpaque(false);
    discountTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
discountTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        discountTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        discountTextFieldFocusLost(evt);
    }
    });
    discountTextField.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseClicked(java.awt.event.MouseEvent evt) {
            discountTextFieldMouseClicked(evt);
        }
    });
    discountTextField.addActionListener(this::discountTextFieldActionPerformed);

    cashReceivedTextField.setBackground(new java.awt.Color(255, 255, 255));
    cashReceivedTextField.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
    cashReceivedTextField.setForeground(new java.awt.Color(150, 150, 165));
    cashReceivedTextField.setText("Enter amount");
    cashReceivedTextField.setBorder(null);
    cashReceivedTextField.setOpaque(false);
    cashReceivedTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
cashReceivedTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        cashReceivedTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        cashReceivedTextFieldFocusLost(evt);
    }
    });
    cashReceivedTextField.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseClicked(java.awt.event.MouseEvent evt) {
            cashReceivedTextFieldMouseClicked(evt);
        }
    });
    cashReceivedTextField.addActionListener(this::cashReceivedTextFieldActionPerformed);

    cashReceivedLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    cashReceivedLabel.setForeground(new java.awt.Color(0, 0, 102));
    cashReceivedLabel.setText("Cash Received");

    javax.swing.GroupLayout BillingSummaryPanelLayout = new javax.swing.GroupLayout(BillingSummaryPanel);
    BillingSummaryPanel.setLayout(BillingSummaryPanelLayout);
    BillingSummaryPanelLayout.setHorizontalGroup(
        BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        .addComponent(customerNameTextField, javax.swing.GroupLayout.Alignment.TRAILING)
        .addComponent(customerPhoneTextField, javax.swing.GroupLayout.Alignment.TRAILING)
        .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
            .addGroup(BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addGroup(BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
                            .addComponent(printButton, javax.swing.GroupLayout.PREFERRED_SIZE, 132, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(clearSaleButton, javax.swing.GroupLayout.DEFAULT_SIZE, 112, Short.MAX_VALUE))
                        .addComponent(jSeparator1)
                        .addComponent(summaryLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
                    .addComponent(subTotalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(totalLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addComponent(cashReceivedTextField))
            .addContainerGap())
        .addComponent(discountTextField, javax.swing.GroupLayout.Alignment.TRAILING)
        .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
            .addGroup(BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(customerNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(CustomerPhoneLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 123, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(discountLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(cashReceivedLabel))
            .addGap(0, 0, Short.MAX_VALUE))
    );
    BillingSummaryPanelLayout.setVerticalGroup(
        BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(BillingSummaryPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(summaryLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 81, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(subTotalLabel)
                .addComponent(totalLabel))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(discountLabel)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(discountTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(cashReceivedLabel)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(cashReceivedTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(customerNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(customerNameTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(CustomerPhoneLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(customerPhoneTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(BillingSummaryPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(printButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(clearSaleButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap())
    );

    removeButton.setBackground(new java.awt.Color(255, 255, 255));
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

    clearCartButton.setBackground(new java.awt.Color(255, 255, 255));
    clearCartButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    clearCartButton.setForeground(new java.awt.Color(0, 0, 0));
    clearCartButton.setText("Clear Cart");
    clearCartButton.setBorder(null);
    clearCartButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    clearCartButton.setOpaque(false);
    clearCartButton.setBorderPainted(false);
    clearCartButton.setContentAreaFilled(false);
    clearCartButton.setFocusPainted(false);
    clearCartButton.setRolloverEnabled(true);
    clearCartButton.setForeground(new java.awt.Color(0, 0, 102));
    clearCartButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    clearCartButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    clearCartButton.addActionListener(this::clearCartButtonActionPerformed);

    jPanel1.setBackground(new java.awt.Color(255, 255, 255));
    jPanel1.setOpaque(false);

    productLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    productLabel.setForeground(new java.awt.Color(0, 0, 102));
    productLabel.setText("Product Barcode");

    productTextField.setBackground(new java.awt.Color(255, 255, 255));
    productTextField.setFont(new java.awt.Font("Segoe UI", 0, 16)); // NOI18N
    productTextField.setForeground(new java.awt.Color(150, 150, 165));
    productTextField.setText("Scan or type barcode");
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
productTextField.addFocusListener(new java.awt.event.FocusAdapter() {
    public void focusGained(java.awt.event.FocusEvent evt) {
        productTextFieldFocusGained(evt);
    }
    public void focusLost(java.awt.event.FocusEvent evt) {
        productTextFieldFocusLost(evt);
    }
    });
    productTextField.addActionListener(this::productTextFieldActionPerformed);

    quantityLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    quantityLabel.setForeground(new java.awt.Color(0, 0, 102));
    quantityLabel.setText("Quantity");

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

addButton.setBackground(new java.awt.Color(0, 0, 102));
addButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
addButton.setForeground(new java.awt.Color(255, 255, 255));
addButton.setText(" Add to Cart");
addButton.setBorder(null);
addButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    addButton.setOpaque(false);
    addButton.setBorderPainted(false);
    addButton.setFocusPainted(false);
    addButton.setRolloverEnabled(true);
    addButton.setBackground(new java.awt.Color(0, 0, 102));
    addButton.setForeground(new java.awt.Color(255, 255, 255));
    addButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    addButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    addButton.addActionListener(this::addButtonActionPerformed);

    javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
    jPanel1.setLayout(jPanel1Layout);
    jPanel1Layout.setHorizontalGroup(
        jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanel1Layout.createSequentialGroup()
            .addGap(21, 21, 21)
            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 152, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(productTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(scanButton, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(jPanel1Layout.createSequentialGroup()
                    .addComponent(quantityLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 124, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(0, 40, Short.MAX_VALUE))
                .addComponent(quantityTextField))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(addButton, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(20, 20, 20))
    );
    jPanel1Layout.setVerticalGroup(
        jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanel1Layout.createSequentialGroup()
            .addContainerGap()
            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(quantityLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGap(18, 18, 18)
            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                .addComponent(productTextField)
                .addGroup(jPanel1Layout.createSequentialGroup()
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(quantityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(addButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(scanButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(2, 2, 2)))
            .addContainerGap(30, Short.MAX_VALUE))
    );

    javax.swing.GroupLayout mainPanelLayout = new javax.swing.GroupLayout(mainPanel);
    mainPanel.setLayout(mainPanelLayout);
    mainPanelLayout.setHorizontalGroup(
        mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(headingPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 1032, Short.MAX_VALUE)
        .addGroup(mainPanelLayout.createSequentialGroup()
            .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(mainPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(mainPanelLayout.createSequentialGroup()
                            .addGap(0, 0, Short.MAX_VALUE)
                            .addComponent(removeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 136, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(18, 18, 18)
                            .addComponent(clearCartButton, javax.swing.GroupLayout.PREFERRED_SIZE, 127, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(jScrollPane1)))
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addComponent(BillingSummaryPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap())
    );
    mainPanelLayout.setVerticalGroup(
        mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(mainPanelLayout.createSequentialGroup()
            .addComponent(headingPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(18, 18, 18)
            .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(mainPanelLayout.createSequentialGroup()
                    .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(18, 18, 18)
                    .addComponent(jScrollPane1)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addGroup(mainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(removeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(clearCartButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(22, 22, 22))
                .addGroup(mainPanelLayout.createSequentialGroup()
                    .addComponent(BillingSummaryPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap())))
    );

    javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
    getContentPane().setLayout(layout);
    layout.setHorizontalGroup(
        layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(mainPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );
    layout.setVerticalGroup(
        layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(mainPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
    );

    pack();
    }// </editor-fold>//GEN-END:initComponents

    private void addButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addButtonActionPerformed
            addProductToCart();
    }//GEN-LAST:event_addButtonActionPerformed

    private void removeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_removeButtonActionPerformed
        int selectedRow = Table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,"Select an item from the cart table first.","No Item Selected",JOptionPane.WARNING_MESSAGE);
            return;
        }
        String productId = String.valueOf(Table.getValueAt(selectedRow, 0));
        int choice = JOptionPane.showConfirmDialog(this,"Remove this item from the cart?","Confirm Remove",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        if (saleManager.removeItemByProductId(productId)) {
            refreshCart();
        }
    }//GEN-LAST:event_removeButtonActionPerformed

    private void clearCartButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearCartButtonActionPerformed
        if (saleManager.isCartEmpty()) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,"Clear all items from the cart?","Confirm Clear Cart",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            saleManager.clearCart();
            refreshCart();
            productTextField.requestFocus();
        }
    }//GEN-LAST:event_clearCartButtonActionPerformed

    private void printButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_printButtonActionPerformed
        if (saleManager.isCartEmpty()) {
            JOptionPane.showMessageDialog(this,"Add at least one product to the cart first.","Cart Is Empty",JOptionPane.WARNING_MESSAGE);
            return;
        }
        String cashText = cashReceivedTextField.getText().trim();
        if (cashText.isEmpty() || cashText.equals("Enter Amount")) {
            JOptionPane.showMessageDialog(this,"Enter the cash received.\nType 0 if the customer pays nothing now.","Cash Required",JOptionPane.WARNING_MESSAGE);
            cashReceivedTextField.requestFocus();
            return;
        }
        if (!cashText.matches("\\d+(\\.\\d{1,2})?")) {
            JOptionPane.showMessageDialog(this,"Cash amount must be numeric.\n"+ "Example: 500 or 500.50","Invalid Cash Amount",JOptionPane.WARNING_MESSAGE);
            cashReceivedTextField.requestFocus();
            return;
        }
        try {
            BigDecimal total = saleManager.getTotal();
            BigDecimal discountGiven = saleManager.getDiscount();
            BigDecimal cashReceived = new BigDecimal(cashText);
            boolean creditSale = cashReceived.compareTo(total) < 0;
            String customerName = "";
            String customerPhone = "";
            if (creditSale) {
                customerName = customerNameTextField.getText().trim();
                customerPhone = customerPhoneTextField.getText().trim();
                if (customerName.equals("Enter customer name")) {
                    customerName = "";
                }
                if (customerPhone.equals("Enter customer phone number")) {
                    customerPhone = "";
                }
                if (!customerName.matches("[A-Za-z][A-Za-z .]{1,49}")) {
                    JOptionPane.showMessageDialog(this,"Enter the customer name (letters and spaces only).","Customer Name Required",JOptionPane.WARNING_MESSAGE);
                    customerNameTextField.requestFocus();
                    return;
                }
                if (!customerPhone.matches("\\+?[0-9]{10,13}")) {
                    JOptionPane.showMessageDialog(this,"Enter a valid phone number (10 to 13 digits).\nExample: 03001234567","Phone Number Required",JOptionPane.WARNING_MESSAGE);
                    customerPhoneTextField.requestFocus();
                    return;
                }
            }
            String discountLine = discountGiven.signum() > 0 ? "Discount: Rs. " + discountGiven + "\n" : "";
            String question;
            if (creditSale) {
                question = "Cash received is less than the grand total.\n\n"
                        + discountLine
                        + "Grand Total: Rs. " + total + "\n"
                        + "Cash Received: Rs. " + cashReceived + "\n"
                        + "Balance Due: Rs. " + total.subtract(cashReceived) + "\n\n"
                        + "Customer: " + customerName + " (" + customerPhone + ")\n\n"
                        + "Save this as a credit sale?";
            } else {
                question = "Complete this sale?\n\n"
                        + discountLine
                        + "Grand Total: Rs. " + total + "\n"
                        + "Cash Received: Rs. " + cashReceived;
            }
            int choice = JOptionPane.showConfirmDialog(this,question,"Confirm Sale",JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            SaleItem[] soldItems = saleManager.getCart();
            int saleId = saleManager.completeSale(customerName, customerPhone, cashReceived);
            String receipt = ReceiptPrinter.createSaleReceipt(saleId, soldItems, discountGiven, total);
            String paymentLines;
            if (creditSale) {
                paymentLines = "\nCustomer: " + customerName
                        + "\nPhone: " + customerPhone
                        + "\nPaid: Rs. " + cashReceived
                        + "\nBalance Due: Rs. " + total.subtract(cashReceived);
            } else {
                paymentLines = "\nCash Received: Rs. " + cashReceived
                        + "\nChange Due: Rs. " + cashReceived.subtract(total);
            }
            JOptionPane.showMessageDialog(this,receipt + paymentLines,"Sale Completed - Invoice #" + saleId,JOptionPane.INFORMATION_MESSAGE);
            try {
                ReceiptPrinter.printOnPrinter(receipt + paymentLines);
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(this,"Sale has been saved, but receipt printing failed:\n"+ e.getMessage(),"Print Warning",JOptionPane.WARNING_MESSAGE);
            }
            productTextField.setText("");
            quantityTextField.setText("");
            cashReceivedTextField.setText("");
            customerNameTextField.setText("");
            customerPhoneTextField.setText("");
            discountTextField.setText("0");
            refreshCart();
            productTextField.requestFocus();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,e.getMessage(),"Sale Could Not Be Completed",JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_printButtonActionPerformed

    private void clearSaleButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearSaleButtonActionPerformed
        if (saleManager.isCartEmpty()&& cashReceivedTextField.getText().trim().isEmpty()) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,"Clear this complete sale?","Confirm Clear Sale",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            clearSaleForm();
        }
    }//GEN-LAST:event_clearSaleButtonActionPerformed

    private void productTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_productTextFieldActionPerformed
        addProductToCart();
    }//GEN-LAST:event_productTextFieldActionPerformed

    private void scanButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_scanButtonActionPerformed
        CameraBarcodeScanner scanner =new CameraBarcodeScanner(this, barcode -> {
            String scannedBarcode = barcode.trim();
            productTextField.setText(scannedBarcode);
                // Agar quantity blank hai to 1 automatic set ho jayegi
                if (quantityTextField.getText().trim().isEmpty()) {quantityTextField.setText("1");}
                // Product ko automatic cart mein add karega
                addProductToCart();
            });
            scanner.setVisible(true);
    }//GEN-LAST:event_scanButtonActionPerformed

    private void quantityTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quantityTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_quantityTextFieldActionPerformed

    private void productTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_productTextFieldFocusGained
                if (productTextField.getText().equals("Scan or type barcode")) {
            productTextField.setText("");
            productTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_productTextFieldFocusGained

    private void productTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_productTextFieldFocusLost
                    if (productTextField.getText().isEmpty()) {
        productTextField.setText("Scan or type barcode");
        productTextField.setForeground(new java.awt.Color(150, 150, 165));
        } 
    }//GEN-LAST:event_productTextFieldFocusLost

    private void customerNameTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_customerNameTextFieldFocusGained
                if (customerNameTextField.getText().equals("Enter customer name")) {
            customerNameTextField.setText("");
            customerNameTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_customerNameTextFieldFocusGained

    private void customerNameTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_customerNameTextFieldFocusLost
            if (customerNameTextField.getText().isEmpty()) {
        customerNameTextField.setText("Enter customer name");
        customerNameTextField.setForeground(new java.awt.Color(150, 150, 165));
        } 
    }//GEN-LAST:event_customerNameTextFieldFocusLost

    private void customerNameTextFieldMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_customerNameTextFieldMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_customerNameTextFieldMouseClicked

    private void customerNameTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_customerNameTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_customerNameTextFieldActionPerformed

    private void customerPhoneTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_customerPhoneTextFieldFocusGained
               if (customerPhoneTextField.getText().equals("Enter customer phone number")) {
            customerPhoneTextField.setText("");
            customerPhoneTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_customerPhoneTextFieldFocusGained

    private void customerPhoneTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_customerPhoneTextFieldFocusLost
          if (customerPhoneTextField.getText().isEmpty()) {
        customerPhoneTextField.setText("Enter customer phone number");
        customerPhoneTextField.setForeground(new java.awt.Color(150, 150, 165));
        } 
    }//GEN-LAST:event_customerPhoneTextFieldFocusLost

    private void customerPhoneTextFieldMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_customerPhoneTextFieldMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_customerPhoneTextFieldMouseClicked

    private void customerPhoneTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_customerPhoneTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_customerPhoneTextFieldActionPerformed

    private void discountTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_discountTextFieldFocusGained
               if (discountTextField.getText().equals("Enter discount amount")) {
            discountTextField.setText("");
            discountTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_discountTextFieldFocusGained

    private void discountTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_discountTextFieldFocusLost
                if (discountTextField.getText().isEmpty()) {
            discountTextField.setText("Enter discount amount");
            discountTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_discountTextFieldFocusLost

    private void discountTextFieldMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_discountTextFieldMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_discountTextFieldMouseClicked

    private void discountTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_discountTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_discountTextFieldActionPerformed

    private void cashReceivedTextFieldFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_cashReceivedTextFieldFocusGained
                       if (cashReceivedTextField.getText().equals("Enter amount")) {
            cashReceivedTextField.setText("");
            cashReceivedTextField.setForeground(java.awt.Color.BLACK);
        }
    }//GEN-LAST:event_cashReceivedTextFieldFocusGained

    private void cashReceivedTextFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_cashReceivedTextFieldFocusLost
                        if (cashReceivedTextField.getText().isEmpty()) {
            cashReceivedTextField.setText("Enter amount");
            cashReceivedTextField.setForeground(new java.awt.Color(150, 150, 165));
        }
    }//GEN-LAST:event_cashReceivedTextFieldFocusLost

    private void cashReceivedTextFieldMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_cashReceivedTextFieldMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_cashReceivedTextFieldMouseClicked

    private void cashReceivedTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashReceivedTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cashReceivedTextFieldActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new SalesAndBillingFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel BillingSummaryPanel;
    private javax.swing.JLabel CustomerPhoneLabel;
    private javax.swing.JTable Table;
    private javax.swing.JButton addButton;
    private javax.swing.JButton backButton;
    private javax.swing.JLabel badrLabel;
    private javax.swing.JLabel cashReceivedLabel;
    private javax.swing.JTextField cashReceivedTextField;
    private javax.swing.JLabel changeDueLabel;
    private javax.swing.JLabel changeDueLabel1;
    private javax.swing.JButton clearCartButton;
    private javax.swing.JButton clearSaleButton;
    private javax.swing.JLabel customerNameLabel;
    private javax.swing.JTextField customerNameTextField;
    private javax.swing.JTextField customerPhoneTextField;
    private javax.swing.JLabel discountLabel;
    private javax.swing.JTextField discountTextField;
    private javax.swing.JLabel grandTotalLabel;
    private javax.swing.JLabel grandTotalLabel1;
    private javax.swing.JPanel headingPanel;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JButton printButton;
    private javax.swing.JLabel productLabel;
    private javax.swing.JTextField productTextField;
    private javax.swing.JLabel quantityLabel;
    private javax.swing.JTextField quantityTextField;
    private javax.swing.JButton removeButton;
    private javax.swing.JLabel salesLabel;
    private javax.swing.JButton scanButton;
    private javax.swing.JLabel subTotalLabel;
    private javax.swing.JLabel summaryLabel;
    private javax.swing.JLabel totalLabel;
    // End of variables declaration//GEN-END:variables
}
