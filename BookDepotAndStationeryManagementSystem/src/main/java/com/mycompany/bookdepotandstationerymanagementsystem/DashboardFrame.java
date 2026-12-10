/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotbackend.StylishHeaderHelper;
import com.mycompany.bookdepotbackend.DashboardManager;
import com.mycompany.bookdepotbackend.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import javax.swing.table.DefaultTableModel;
/**
 *
 * @author Hammad Sajjad Awan
 */
public class DashboardFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(DashboardFrame.class.getName());
    private final DashboardManager dashboardManager = new DashboardManager();
   
    /**
     * Creates new form DashboardFrame
     */
    public DashboardFrame() {
        initComponents();
         StylishHeaderHelper.applyToPanel(headingPanel);
        String fullName = com.mycompany.bookdepotbackend.UserManager.getCurrentFullName();
        userNameLabel.setText(fullName.isEmpty() ? "Admin" : fullName);
        loadDashboardData();
        monthLabel.setText("Monthly Profit");
        monthPanel.setToolTipText("Current month's profit");
        this.setExtendedState(javax.swing.JFrame.MAXIMIZED_BOTH);
        getContentPane().removeAll();
        getContentPane().setBackground(MainPanel.getBackground());
        getContentPane().setLayout(new java.awt.BorderLayout());
        javax.swing.JScrollPane pageScroll = new javax.swing.JScrollPane(MainPanel);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(MainPanel.getBackground());
        pageScroll.getVerticalScrollBar().setUnitIncrement(24);
        getContentPane().add(pageScroll, java.awt.BorderLayout.CENTER);
        transactionTable.setDefaultEditor(Object.class, null);
        lowStockAlertTable.setDefaultEditor(Object.class, null);
    }
    
    private void showOverdueDuesDetails() {
        try {
            String[][] rows = dashboardManager.getOverdueDuesRows();
            if (rows.length == 0) {
                javax.swing.JOptionPane.showMessageDialog(
                        this,
                        "No customer has unpaid dues older than 30 days.",
                        "Overdue Dues (30d+)",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String[] cols = {"Customer Name & Phone", "Invoice No.", "Last Activity Date", "Overdue By", "Pending Balance"};
            DefaultTableModel model = new DefaultTableModel(rows, cols);
            javax.swing.JTable table = new javax.swing.JTable(model);
            table.setDefaultEditor(Object.class, null);
            table.setRowHeight(26);
            table.setSelectionBackground(new java.awt.Color(235, 175, 52));
            table.setSelectionForeground(new java.awt.Color(0, 0, 102));
            table.getTableHeader().setBackground(new java.awt.Color(0, 0, 102));
            table.getTableHeader().setForeground(java.awt.Color.WHITE);
            table.getTableHeader().setFont(table.getFont().deriveFont(java.awt.Font.BOLD));

            table.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        int r = table.getSelectedRow();
                        if (r == -1) {
                            return;
                        }
                        String customer = String.valueOf(table.getValueAt(r, 0));
                        String invoice = String.valueOf(table.getValueAt(r, 1));
                        String dueText = String.valueOf(table.getValueAt(r, 4)).replace("Rs.", "").trim();
                        String input = javax.swing.JOptionPane.showInputDialog(
                                table,
                                "Customer: " + customer + "\nInvoice: " + invoice + "\nBalance Due: Rs. " + dueText + "\n\nEnter amount received now:",
                                "Receive Overdue Payment",
                                javax.swing.JOptionPane.QUESTION_MESSAGE);
                        if (input == null || input.trim().isEmpty()) {
                            return;
                        }
                        try {
                            if (!input.trim().matches("\\d+(\\.\\d{1,2})?")) {
                                throw new SQLException("Enter a valid amount. Example: 500 or 500.50");
                            }
                            new com.mycompany.bookdepotbackend.SaleManager().payDue(invoice, new BigDecimal(input.trim()));
                            javax.swing.JOptionPane.showMessageDialog(table, "Payment saved.");
                            loadDashboardData();
                            String[][] updated = dashboardManager.getOverdueDuesRows();
                            model.setDataVector(updated, cols);
                        } catch (SQLException ex) {
                            javax.swing.JOptionPane.showMessageDialog(table, ex.getMessage(), "Payment Error", javax.swing.JOptionPane.WARNING_MESSAGE);
                        }
                    }
                }
            });

            javax.swing.JPanel container = new javax.swing.JPanel(new java.awt.BorderLayout(0, 8));
            javax.swing.JScrollPane scrollPane = new javax.swing.JScrollPane(table);
            scrollPane.setPreferredSize(new java.awt.Dimension(740, 250));
            javax.swing.JLabel hint = new javax.swing.JLabel("Tip: Double-click any row to receive payment, or open Reports -> Customer Ledger for full history.");
            hint.setForeground(new java.awt.Color(80, 80, 100));
            container.add(scrollPane, java.awt.BorderLayout.CENTER);
            container.add(hint, java.awt.BorderLayout.SOUTH);

            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    container,
                    "Overdue Customer Dues - 30+ Days (" + rows.length + " Record(s))",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "Could not load overdue customer dues:\n" + e.getMessage(),
                    "Error",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }
    
   private void loadDashboardData() {
        try {
            int totalProducts = dashboardManager.getTotalProducts();
            java.math.BigDecimal todaySales = dashboardManager.getTodaySales();
            java.math.BigDecimal monthlyProfit = dashboardManager.getCurrentMonthProfit();
            int suppliers = dashboardManager.getSupplierCount();
            Product[] lowStockProducts = dashboardManager.getLowStockProducts();
            int overdueDuesCount = dashboardManager.getOverdueDuesCount();
            String[][] recentSales = dashboardManager.getRecentSalesRows();

            jLabel3.setText(String.valueOf(totalProducts));
            jLabel6.setText("Rs. " + todaySales.setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel8.setText("Rs. " + monthlyProfit.setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel10.setText(String.valueOf(lowStockProducts.length));
            overdueDuesCountLabel.setText(String.valueOf(overdueDuesCount));
            overdueDuesCountLabel.setForeground(
                    overdueDuesCount > 0 ? new java.awt.Color(180, 0, 0) : java.awt.Color.BLACK);
            jLabel12.setText(String.valueOf(suppliers));

            DefaultTableModel salesModel = (DefaultTableModel) transactionTable.getModel();
            salesModel.setRowCount(0);
            for (int i = 0; i < recentSales.length; i++) {
                salesModel.addRow(recentSales[i]);
            }
            DefaultTableModel lowStockModel = (DefaultTableModel) lowStockAlertTable.getModel();
            lowStockModel.setRowCount(0);
            for (int i = 0; i < lowStockProducts.length; i++) {
                Product product = lowStockProducts[i];
                lowStockModel.addRow(new Object[]{product.getName(), product.getQuantity(), product.getReorderLevel()});
            }
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this, "Could not load dashboard data:\n" + e.getMessage(),
                    "Dashboard Error", javax.swing.JOptionPane.ERROR_MESSAGE);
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

        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        MainPanel = new javax.swing.JPanel();
        mainMenuPanel = (new javax.swing.JPanel() {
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
        mainMenuLabel = new javax.swing.JLabel();
        btnDashboard = new javax.swing.JButton();
        btnProducts = new javax.swing.JButton();
        btnInventory = new javax.swing.JButton();
        btnSales = new javax.swing.JButton();
        btnPurchases = new javax.swing.JButton();
        btnReports = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        userNameLabel = new javax.swing.JLabel();
        Panel = new javax.swing.JPanel();
        productPanel = (new javax.swing.JPanel() {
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
        jLabel3 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        salesPanel = (new javax.swing.JPanel() {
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
        salesLabel = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        monthPanel = (new javax.swing.JPanel() {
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
        monthLabel = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        QuickActionsLabel = new javax.swing.JLabel();
        QuickActionsPanel = new javax.swing.JPanel();
        newInvoiceButton = new javax.swing.JButton();
        AddProductButton = new javax.swing.JButton();
        inventoryButton = new javax.swing.JButton();
        reportButton = new javax.swing.JButton();
        tablePanel = new javax.swing.JPanel();
        jScrollPane3 = new javax.swing.JScrollPane();
        transactionTable = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        lowStockAlertTable = new javax.swing.JTable();
        transactionsAndLowStokcPanel = new javax.swing.JPanel();
        recentTransactionsLabel = new javax.swing.JLabel();
        lowStockAlertsLabel = new javax.swing.JLabel();
        headingPanel = new javax.swing.JPanel();
        BadrLabel = new javax.swing.JLabel();
        systemLabel = new javax.swing.JLabel();
        overviewPanel = new javax.swing.JPanel();
        DashboardLabel = new javax.swing.JLabel();
        Label = new javax.swing.JLabel();
        JPanel1 = new javax.swing.JPanel();
        alertPanel = (new javax.swing.JPanel() {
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
        lowStockAlertLabel = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        suppliersPanel = (new javax.swing.JPanel() {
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
        suppliersLabel = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        overdueDuesCountPanel = (new javax.swing.JPanel() {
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
        lowStockAlertLabel1 = new javax.swing.JLabel();
        overdueDuesCountLabel = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(jTable1);

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("AL-BADR BOOK DEPOT");
        setPreferredSize(new java.awt.Dimension(1205, 690));

        MainPanel.setBackground(new java.awt.Color(245, 242, 232));
        MainPanel.setPreferredSize(new java.awt.Dimension(1205, 690));

        mainMenuPanel.setBackground(new java.awt.Color(23, 58, 95));
        mainMenuPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainMenuPanel.setOpaque(false);

        mainMenuLabel.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        mainMenuLabel.setForeground(new java.awt.Color(255, 255, 255));
        mainMenuLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        mainMenuLabel.setText("Welcome Back, ");

        btnDashboard.setBackground(new java.awt.Color(255, 153, 51));
        btnDashboard.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDashboard.setForeground(new java.awt.Color(31, 58, 95));
        btnDashboard.setIcon(new javax.swing.ImageIcon(getClass().getResource("/dashboard_32.png"))); // NOI18N
        btnDashboard.setText("Dashboard");
        btnDashboard.setBorder(null);
        btnDashboard.setBorderPainted(false);
        btnDashboard.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnDashboard.setOpaque(false);
        btnDashboard.setBorderPainted(false);
        btnDashboard.setFocusPainted(false);
        btnDashboard.setRolloverEnabled(true);
        btnDashboard.setBackground(new java.awt.Color(255, 153, 51));
        btnDashboard.setForeground(new java.awt.Color(0, 0, 102));
        btnDashboard.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnDashboard.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnDashboard.addActionListener(this::btnDashboardActionPerformed);

        btnProducts.setBackground(new java.awt.Color(255, 255, 255));
        btnProducts.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProducts.setForeground(new java.awt.Color(31, 58, 95));
        btnProducts.setIcon(new javax.swing.ImageIcon(getClass().getResource("/products_32.png"))); // NOI18N
        btnProducts.setText("Products");
        btnProducts.setBorder(null);
        btnProducts.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnProducts.setOpaque(false);
        btnProducts.setBorderPainted(false);
        btnProducts.setFocusPainted(false);
        btnProducts.setRolloverEnabled(true);
        btnProducts.setBackground(new java.awt.Color(255, 255, 255));
        btnProducts.setForeground(new java.awt.Color(0, 0, 102));
        btnProducts.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnProducts.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnProducts.addActionListener(this::btnProductsActionPerformed);

        btnInventory.setBackground(new java.awt.Color(255, 255, 255));
        btnInventory.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnInventory.setForeground(new java.awt.Color(31, 58, 95));
        btnInventory.setIcon(new javax.swing.ImageIcon(getClass().getResource("/inventoryy_32.png"))); // NOI18N
        btnInventory.setText("Inventory");
        btnInventory.setBorder(null);
        btnInventory.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnInventory.setOpaque(false);
        btnInventory.setBorderPainted(false);
        btnInventory.setFocusPainted(false);
        btnInventory.setRolloverEnabled(true);
        btnInventory.setBackground(new java.awt.Color(255, 255, 255));
        btnInventory.setForeground(new java.awt.Color(0, 0, 102));
        btnInventory.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnInventory.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnInventory.addActionListener(this::btnInventoryActionPerformed);

        btnSales.setBackground(new java.awt.Color(255, 255, 255));
        btnSales.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSales.setForeground(new java.awt.Color(31, 58, 95));
        btnSales.setIcon(new javax.swing.ImageIcon(getClass().getResource("/sales_32.png"))); // NOI18N
        btnSales.setText("Sales & Billing");
        btnSales.setBorder(null);
        btnSales.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnSales.setOpaque(false);
        btnSales.setBorderPainted(false);
        btnSales.setFocusPainted(false);
        btnSales.setRolloverEnabled(true);
        btnSales.setBackground(new java.awt.Color(255, 255, 255));
        btnSales.setForeground(new java.awt.Color(0, 0, 102));
        btnSales.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnSales.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnSales.addActionListener(this::btnSalesActionPerformed);

        btnPurchases.setBackground(new java.awt.Color(255, 255, 255));
        btnPurchases.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPurchases.setForeground(new java.awt.Color(31, 58, 95));
        btnPurchases.setIcon(new javax.swing.ImageIcon(getClass().getResource("/purchases_32.png"))); // NOI18N
        btnPurchases.setText("Purchases");
        btnPurchases.setBorder(null);
        btnPurchases.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnPurchases.setOpaque(false);
        btnPurchases.setBorderPainted(false);
        btnPurchases.setFocusPainted(false);
        btnPurchases.setRolloverEnabled(true);
        btnPurchases.setBackground(new java.awt.Color(255, 255, 255));
        btnPurchases.setForeground(new java.awt.Color(0, 0, 102));
        btnPurchases.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnPurchases.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnPurchases.addActionListener(this::btnPurchasesActionPerformed);

        btnReports.setBackground(new java.awt.Color(255, 255, 255));
        btnReports.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReports.setForeground(new java.awt.Color(31, 58, 95));
        btnReports.setIcon(new javax.swing.ImageIcon(getClass().getResource("/reportss_32.png"))); // NOI18N
        btnReports.setText("Reports");
        btnReports.setBorder(null);
        btnReports.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnReports.setOpaque(false);
        btnReports.setBorderPainted(false);
        btnReports.setFocusPainted(false);
        btnReports.setRolloverEnabled(true);
        btnReports.setBackground(new java.awt.Color(255, 255, 255));
        btnReports.setForeground(new java.awt.Color(0, 0, 102));
        btnReports.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnReports.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnReports.addActionListener(this::btnReportsActionPerformed);

        btnLogout.setBackground(new java.awt.Color(204, 0, 0));
        btnLogout.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnLogout.setForeground(new java.awt.Color(31, 58, 95));
        btnLogout.setIcon(new javax.swing.ImageIcon(getClass().getResource("/logout_32.png"))); // NOI18N
        btnLogout.setText("Logout");
        btnLogout.setBorder(null);
        btnLogout.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        btnLogout.setOpaque(false);
        btnLogout.setBorderPainted(false);
        btnLogout.setFocusPainted(false);
        btnLogout.setRolloverEnabled(true);
        btnLogout.setBackground(new java.awt.Color(204, 0, 0));
        btnLogout.setForeground(new java.awt.Color(0, 0, 102));
        btnLogout.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        btnLogout.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnLogout.addActionListener(this::btnLogoutActionPerformed);

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/profile_avatar_48.png"))); // NOI18N
        jLabel1.setText("jLabel1");

        userNameLabel.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        userNameLabel.setForeground(new java.awt.Color(255, 255, 255));
        userNameLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout mainMenuPanelLayout = new javax.swing.GroupLayout(mainMenuPanel);
        mainMenuPanel.setLayout(mainMenuPanelLayout);
        mainMenuPanelLayout.setHorizontalGroup(
            mainMenuPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mainMenuPanelLayout.createSequentialGroup()
                .addGroup(mainMenuPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(userNameLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(mainMenuPanelLayout.createSequentialGroup()
                        .addGap(27, 27, 27)
                        .addGroup(mainMenuPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(mainMenuPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(btnReports, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnPurchases, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnSales, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 208, Short.MAX_VALUE)
                                .addComponent(btnInventory, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnProducts, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnDashboard, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                        .addGap(0, 12, Short.MAX_VALUE))
                    .addComponent(mainMenuLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(mainMenuPanelLayout.createSequentialGroup()
                .addGap(98, 98, 98)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        mainMenuPanelLayout.setVerticalGroup(
            mainMenuPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mainMenuPanelLayout.createSequentialGroup()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(mainMenuLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(userNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnDashboard, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnProducts)
                .addGap(12, 12, 12)
                .addComponent(btnInventory, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnSales)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnPurchases, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnReports)
                .addGap(59, 59, 59)
                .addComponent(btnLogout)
                .addContainerGap())
        );

        Panel.setBackground(new java.awt.Color(245, 242, 232));
        Panel.setLayout(new java.awt.GridLayout(1, 3, 30, 0));

        productPanel.setBackground(new java.awt.Color(255, 255, 255));
        productPanel.setOpaque(false);

        productLabel.setForeground(new java.awt.Color(90, 90, 110));
        productLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        productLabel.setText("Total Products");
        productLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                productLabelMouseClicked(evt);
            }
        });

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(0, 0, 0));
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("0");

        jLabel5.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-products-32.png"))); // NOI18N

        javax.swing.GroupLayout productPanelLayout = new javax.swing.GroupLayout(productPanel);
        productPanel.setLayout(productPanelLayout);
        productPanelLayout.setHorizontalGroup(
            productPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, productPanelLayout.createSequentialGroup()
                .addContainerGap(26, Short.MAX_VALUE)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(productPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 213, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 207, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        productPanelLayout.setVerticalGroup(
            productPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(productPanelLayout.createSequentialGroup()
                .addGroup(productPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(productPanelLayout.createSequentialGroup()
                        .addGap(14, 14, 14)
                        .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, 49, Short.MAX_VALUE))
                    .addGroup(productPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(productLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(11, Short.MAX_VALUE))
        );

        Panel.add(productPanel);

        salesPanel.setBackground(new java.awt.Color(255, 255, 255));
        salesPanel.setOpaque(false);

        salesLabel.setBackground(new java.awt.Color(255, 255, 255));
        salesLabel.setForeground(new java.awt.Color(90, 90, 110));
        salesLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        salesLabel.setText("Today's Sales");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(0, 0, 0));
        jLabel6.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel6.setText("Rs. 0");

        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-today-32.png"))); // NOI18N

        javax.swing.GroupLayout salesPanelLayout = new javax.swing.GroupLayout(salesPanel);
        salesPanel.setLayout(salesPanelLayout);
        salesPanelLayout.setHorizontalGroup(
            salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, salesPanelLayout.createSequentialGroup()
                .addContainerGap(17, Short.MAX_VALUE)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(salesLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 213, Short.MAX_VALUE)
                    .addComponent(jLabel6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(15, 15, 15))
        );
        salesPanelLayout.setVerticalGroup(
            salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(salesPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(salesPanelLayout.createSequentialGroup()
                        .addComponent(salesLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 2, Short.MAX_VALUE)))
                .addContainerGap())
        );

        Panel.add(salesPanel);

        monthPanel.setBackground(new java.awt.Color(255, 255, 255));
        monthPanel.setOpaque(false);

        monthLabel.setForeground(new java.awt.Color(90, 90, 110));
        monthLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        monthLabel.setText("Month");

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(0, 0, 0));
        jLabel8.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel8.setText("0 ");

        jLabel4.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-month-32.png"))); // NOI18N

        javax.swing.GroupLayout monthPanelLayout = new javax.swing.GroupLayout(monthPanel);
        monthPanel.setLayout(monthPanelLayout);
        monthPanelLayout.setHorizontalGroup(
            monthPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, monthPanelLayout.createSequentialGroup()
                .addContainerGap(25, Short.MAX_VALUE)
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(monthPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(monthLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 214, Short.MAX_VALUE)
                    .addComponent(jLabel8, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        monthPanelLayout.setVerticalGroup(
            monthPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(monthPanelLayout.createSequentialGroup()
                .addGroup(monthPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(monthPanelLayout.createSequentialGroup()
                        .addComponent(monthLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(8, Short.MAX_VALUE))
        );

        Panel.add(monthPanel);

        QuickActionsLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        QuickActionsLabel.setForeground(new java.awt.Color(31, 58, 95));
        QuickActionsLabel.setText("Quick Actions");

        QuickActionsPanel.setBackground(new java.awt.Color(245, 242, 232));
        QuickActionsPanel.setLayout(new java.awt.GridLayout(1, 4, 10, 0));

        newInvoiceButton.setBackground(new java.awt.Color(0, 0, 102));
        newInvoiceButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        newInvoiceButton.setForeground(new java.awt.Color(255, 255, 255));
        newInvoiceButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/invoice_32.png"))); // NOI18N
        newInvoiceButton.setText("New Invoice");
        newInvoiceButton.setBorder(null);
        newInvoiceButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        newInvoiceButton.setOpaque(false);
        newInvoiceButton.setBorderPainted(false);
        newInvoiceButton.setFocusPainted(false);
        newInvoiceButton.setRolloverEnabled(true);
        newInvoiceButton.setBackground(new java.awt.Color(0, 0, 102));
        newInvoiceButton.setForeground(java.awt.Color.WHITE);
        newInvoiceButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        newInvoiceButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        newInvoiceButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        newInvoiceButton.addActionListener(this::newInvoiceButtonActionPerformed);
        QuickActionsPanel.add(newInvoiceButton);

        AddProductButton.setBackground(new java.awt.Color(0, 0, 102));
        AddProductButton.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        AddProductButton.setForeground(new java.awt.Color(255, 255, 255));
        AddProductButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/add_32.png"))); // NOI18N
        AddProductButton.setText("Add Product");
        AddProductButton.setBorder(null);
        AddProductButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        AddProductButton.setOpaque(false);
        AddProductButton.setBorderPainted(false);
        AddProductButton.setFocusPainted(false);
        AddProductButton.setRolloverEnabled(true);
        AddProductButton.setBackground(new java.awt.Color(0, 0, 102));
        AddProductButton.setForeground(java.awt.Color.WHITE);
        AddProductButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        AddProductButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        AddProductButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        AddProductButton.addActionListener(this::AddProductButtonActionPerformed);
        QuickActionsPanel.add(AddProductButton);

        inventoryButton.setBackground(new java.awt.Color(0, 0, 102));
        inventoryButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        inventoryButton.setForeground(new java.awt.Color(255, 255, 255));
        inventoryButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/inventory_32.png"))); // NOI18N
        inventoryButton.setText("Order Inventory");
        inventoryButton.setBorder(null);
        inventoryButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        inventoryButton.setOpaque(false);
        inventoryButton.setBorderPainted(false);
        inventoryButton.setFocusPainted(false);
        inventoryButton.setRolloverEnabled(true);
        inventoryButton.setBackground(new java.awt.Color(0, 0, 102));
        inventoryButton.setForeground(java.awt.Color.WHITE);
        inventoryButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        inventoryButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        inventoryButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        inventoryButton.addActionListener(this::inventoryButtonActionPerformed);
        QuickActionsPanel.add(inventoryButton);

        reportButton.setBackground(new java.awt.Color(0, 0, 102));
        reportButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        reportButton.setForeground(new java.awt.Color(255, 255, 255));
        reportButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/reports_32.png"))); // NOI18N
        reportButton.setText("Generate Report");
        reportButton.setBorder(null);
        reportButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
        reportButton.setOpaque(false);
        reportButton.setBorderPainted(false);
        reportButton.setFocusPainted(false);
        reportButton.setRolloverEnabled(true);
        reportButton.setBackground(new java.awt.Color(0, 0, 102));
        reportButton.setForeground(java.awt.Color.WHITE);
        reportButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        reportButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        reportButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        reportButton.addActionListener(this::reportButtonActionPerformed);
        QuickActionsPanel.add(reportButton);

        tablePanel.setBackground(new java.awt.Color(245, 242, 232));
        tablePanel.setLayout(new java.awt.GridLayout(1, 2, 10, 0));

        jScrollPane3.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        transactionTable.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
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
        transactionTable.setBackground(new java.awt.Color(255, 255, 255));
        transactionTable.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        transactionTable.setForeground(new java.awt.Color(0, 0, 0));
        transactionTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Invoice No", "Date & Time", "Items", "Total (Rs.)"
            }
        ));
        transactionTable.setRowHeight(23);
        transactionTable.setSelectionBackground(new java.awt.Color(232, 168, 56));
        transactionTable.setSelectionForeground(new java.awt.Color(0, 0, 102));
        jScrollPane3.setViewportView(transactionTable);

        tablePanel.add(jScrollPane3);

        lowStockAlertTable.setBackground(new java.awt.Color(255, 255, 255));
        lowStockAlertTable.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        lowStockAlertTable.setForeground(new java.awt.Color(0, 0, 0));
        lowStockAlertTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Product", "Stock", "Reorder Level"
            }
        ));
        lowStockAlertTable.setRowHeight(23);
        lowStockAlertTable.setSelectionBackground(new java.awt.Color(232, 168, 56));
        lowStockAlertTable.setSelectionForeground(new java.awt.Color(0, 0, 102));
        lowStockAlertTable.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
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
        jScrollPane2.setViewportView(lowStockAlertTable);

        tablePanel.add(jScrollPane2);

        transactionsAndLowStokcPanel.setBackground(new java.awt.Color(245, 242, 232));
        transactionsAndLowStokcPanel.setLayout(new java.awt.GridLayout(1, 2, 10, 0));

        recentTransactionsLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        recentTransactionsLabel.setForeground(new java.awt.Color(31, 58, 95));
        recentTransactionsLabel.setText("Recent Transactions");
        transactionsAndLowStokcPanel.add(recentTransactionsLabel);

        lowStockAlertsLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lowStockAlertsLabel.setForeground(new java.awt.Color(31, 58, 95));
        lowStockAlertsLabel.setText("Low Stock Alerts");
        transactionsAndLowStokcPanel.add(lowStockAlertsLabel);

        headingPanel.setBackground(new java.awt.Color(0, 0, 102));

        BadrLabel.setFont(new java.awt.Font("Segoe UI", 1, 30)); // NOI18N
        BadrLabel.setForeground(new java.awt.Color(255, 255, 255));
        BadrLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        BadrLabel.setText("AL-BADR BOOK DEPOT");

        systemLabel.setFont(new java.awt.Font("Segoe UI", 1, 10)); // NOI18N
        systemLabel.setForeground(new java.awt.Color(232, 168, 56));
        systemLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        systemLabel.setText("BOOK & STATIONERY MANAGEMENT SYSTEM");

        javax.swing.GroupLayout headingPanelLayout = new javax.swing.GroupLayout(headingPanel);
        headingPanel.setLayout(headingPanelLayout);
        headingPanelLayout.setHorizontalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(BadrLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addComponent(systemLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        headingPanelLayout.setVerticalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(BadrLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(systemLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 14, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        overviewPanel.setBackground(new java.awt.Color(245, 242, 232));

        DashboardLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        DashboardLabel.setForeground(new java.awt.Color(0, 0, 102));
        DashboardLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        DashboardLabel.setText("DashBoard Overview");

        Label.setFont(new java.awt.Font("Segoe UI", 1, 10)); // NOI18N
        Label.setForeground(new java.awt.Color(0, 0, 102));
        Label.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        Label.setText("Monitor your shop at a glance");

        javax.swing.GroupLayout overviewPanelLayout = new javax.swing.GroupLayout(overviewPanel);
        overviewPanel.setLayout(overviewPanelLayout);
        overviewPanelLayout.setHorizontalGroup(
            overviewPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(overviewPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(DashboardLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(overviewPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(overviewPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(Label, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
        );
        overviewPanelLayout.setVerticalGroup(
            overviewPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(overviewPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(DashboardLabel)
                .addContainerGap(19, Short.MAX_VALUE))
            .addGroup(overviewPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(overviewPanelLayout.createSequentialGroup()
                    .addGap(37, 37, 37)
                    .addComponent(Label, javax.swing.GroupLayout.PREFERRED_SIZE, 14, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
        );

        JPanel1.setBackground(new java.awt.Color(245, 242, 232));
        JPanel1.setLayout(new java.awt.GridLayout(1, 3, 30, 0));

        alertPanel.setBackground(new java.awt.Color(255, 255, 255));
        alertPanel.setOpaque(false);

        lowStockAlertLabel.setForeground(new java.awt.Color(90, 90, 110));
        lowStockAlertLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lowStockAlertLabel.setText("Low Stock Alerts");

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(0, 0, 0));
        jLabel10.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel10.setText("0");

        jLabel7.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-low-stock-32.png"))); // NOI18N

        javax.swing.GroupLayout alertPanelLayout = new javax.swing.GroupLayout(alertPanel);
        alertPanel.setLayout(alertPanelLayout);
        alertPanelLayout.setHorizontalGroup(
            alertPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, alertPanelLayout.createSequentialGroup()
                .addContainerGap(24, Short.MAX_VALUE)
                .addComponent(jLabel7)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(alertPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lowStockAlertLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 215, Short.MAX_VALUE))
                .addContainerGap())
        );
        alertPanelLayout.setVerticalGroup(
            alertPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(alertPanelLayout.createSequentialGroup()
                .addGroup(alertPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(alertPanelLayout.createSequentialGroup()
                        .addComponent(lowStockAlertLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 14, Short.MAX_VALUE))
                    .addComponent(jLabel7, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        JPanel1.add(alertPanel);

        suppliersPanel.setBackground(new java.awt.Color(255, 255, 255));
        suppliersPanel.setOpaque(false);

        suppliersLabel.setForeground(new java.awt.Color(90, 90, 110));
        suppliersLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        suppliersLabel.setText("Suppliers");

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(0, 0, 0));
        jLabel12.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel12.setText(" 0");

        jLabel9.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel9.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-suppliers-32.png"))); // NOI18N

        javax.swing.GroupLayout suppliersPanelLayout = new javax.swing.GroupLayout(suppliersPanel);
        suppliersPanel.setLayout(suppliersPanelLayout);
        suppliersPanelLayout.setHorizontalGroup(
            suppliersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, suppliersPanelLayout.createSequentialGroup()
                .addContainerGap(14, Short.MAX_VALUE)
                .addComponent(jLabel9)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(suppliersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(suppliersLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 225, Short.MAX_VALUE))
                .addContainerGap())
        );
        suppliersPanelLayout.setVerticalGroup(
            suppliersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(suppliersPanelLayout.createSequentialGroup()
                .addGroup(suppliersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(suppliersPanelLayout.createSequentialGroup()
                        .addComponent(suppliersLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 14, Short.MAX_VALUE))
                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        JPanel1.add(suppliersPanel);

        overdueDuesCountPanel.setBackground(new java.awt.Color(255, 255, 255));
        overdueDuesCountPanel.setOpaque(false);
        overdueDuesCountPanel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                overdueDuesCountPanelMouseClicked(evt);
            }
        });

        lowStockAlertLabel1.setForeground(new java.awt.Color(90, 90, 110));
        lowStockAlertLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lowStockAlertLabel1.setText("Overdue Customer Dues");

        overdueDuesCountLabel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        overdueDuesCountLabel.setForeground(new java.awt.Color(0, 0, 0));
        overdueDuesCountLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        overdueDuesCountLabel.setText("0");

        jLabel13.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel13.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-low-stock-32.png"))); // NOI18N

        javax.swing.GroupLayout overdueDuesCountPanelLayout = new javax.swing.GroupLayout(overdueDuesCountPanel);
        overdueDuesCountPanel.setLayout(overdueDuesCountPanelLayout);
        overdueDuesCountPanelLayout.setHorizontalGroup(
            overdueDuesCountPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, overdueDuesCountPanelLayout.createSequentialGroup()
                .addContainerGap(27, Short.MAX_VALUE)
                .addComponent(jLabel13)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(overdueDuesCountPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(lowStockAlertLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, 206, Short.MAX_VALUE)
                    .addComponent(overdueDuesCountLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        overdueDuesCountPanelLayout.setVerticalGroup(
            overdueDuesCountPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(overdueDuesCountPanelLayout.createSequentialGroup()
                .addGroup(overdueDuesCountPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(overdueDuesCountPanelLayout.createSequentialGroup()
                        .addComponent(lowStockAlertLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(overdueDuesCountLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 14, Short.MAX_VALUE))
                    .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        JPanel1.add(overdueDuesCountPanel);

        javax.swing.GroupLayout MainPanelLayout = new javax.swing.GroupLayout(MainPanel);
        MainPanel.setLayout(MainPanelLayout);
        MainPanelLayout.setHorizontalGroup(
            MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
            .addGroup(MainPanelLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(mainMenuPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MainPanelLayout.createSequentialGroup()
                        .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(transactionsAndLowStokcPanel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(tablePanel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                        .addGap(6, 6, 6))
                    .addComponent(QuickActionsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(MainPanelLayout.createSequentialGroup()
                        .addComponent(QuickActionsLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MainPanelLayout.createSequentialGroup()
                        .addComponent(JPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, 910, Short.MAX_VALUE)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MainPanelLayout.createSequentialGroup()
                        .addComponent(Panel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addContainerGap())))
            .addComponent(headingPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(overviewPanel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        MainPanelLayout.setVerticalGroup(
            MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(MainPanelLayout.createSequentialGroup()
                .addComponent(headingPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(overviewPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(MainPanelLayout.createSequentialGroup()
                        .addGap(14, 14, 14)
                        .addComponent(Panel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(JPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(QuickActionsLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(QuickActionsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(transactionsAndLowStokcPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(tablePanel, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                    .addComponent(mainMenuPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        getContentPane().add(MainPanel, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnDashboardActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDashboardActionPerformed

    }//GEN-LAST:event_btnDashboardActionPerformed

    private void btnProductsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProductsActionPerformed
        new ProductFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnProductsActionPerformed

    private void btnInventoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnInventoryActionPerformed
    OwnerSecurityDialog dialog = new OwnerSecurityDialog(this, true);
            dialog.setVisible(true);
            if (!dialog.isAuthorized()) {
                javax.swing.JOptionPane.showMessageDialog(this, "Access Denied: Owner verification required.");
                return;
            }
            new InventoryFrame().setVisible(true);
            this.dispose();
    }//GEN-LAST:event_btnInventoryActionPerformed

    private void btnSalesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSalesActionPerformed
        new SalesAndBillingFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnSalesActionPerformed

    private void btnPurchasesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPurchasesActionPerformed
    OwnerSecurityDialog dialog = new OwnerSecurityDialog(this, true);
        dialog.setVisible(true);
        if (!dialog.isAuthorized()) {
            javax.swing.JOptionPane.showMessageDialog(this, "Access Denied: Owner verification required.");
            return;
        }
        new PurchaseFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnPurchasesActionPerformed

    private void btnReportsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReportsActionPerformed
        new ReportFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnReportsActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLogoutActionPerformed
        int confirm = javax.swing.JOptionPane.showConfirmDialog(this,"Are you sure you want to logout?","Logout",
                javax.swing.JOptionPane.YES_NO_OPTION);
        if (confirm == javax.swing.JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            this.dispose();
        }
    }//GEN-LAST:event_btnLogoutActionPerformed

    private void newInvoiceButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_newInvoiceButtonActionPerformed
        new SalesAndBillingFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_newInvoiceButtonActionPerformed

    private void AddProductButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AddProductButtonActionPerformed
        new ProductFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_AddProductButtonActionPerformed

    private void inventoryButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_inventoryButtonActionPerformed
    OwnerSecurityDialog dialog = new OwnerSecurityDialog(this, true);
            dialog.setVisible(true);
            if (!dialog.isAuthorized()) {
                javax.swing.JOptionPane.showMessageDialog(this, "Access Denied: Owner verification required.");
                return;
            }
            new PurchaseFrame().setVisible(true);
            this.dispose();
    }//GEN-LAST:event_inventoryButtonActionPerformed

    private void reportButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reportButtonActionPerformed
        new ReportFrame().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_reportButtonActionPerformed

    private void productLabelMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_productLabelMouseClicked
        
    }//GEN-LAST:event_productLabelMouseClicked

    private void overdueDuesCountPanelMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_overdueDuesCountPanelMouseClicked
        showOverdueDuesDetails();
    }//GEN-LAST:event_overdueDuesCountPanelMouseClicked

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
        java.awt.EventQueue.invokeLater(() -> new DashboardFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton AddProductButton;
    private javax.swing.JLabel BadrLabel;
    private javax.swing.JLabel DashboardLabel;
    private javax.swing.JPanel JPanel1;
    private javax.swing.JLabel Label;
    private javax.swing.JPanel MainPanel;
    private javax.swing.JPanel Panel;
    private javax.swing.JLabel QuickActionsLabel;
    private javax.swing.JPanel QuickActionsPanel;
    private javax.swing.JPanel alertPanel;
    private javax.swing.JButton btnDashboard;
    private javax.swing.JButton btnInventory;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnProducts;
    private javax.swing.JButton btnPurchases;
    private javax.swing.JButton btnReports;
    private javax.swing.JButton btnSales;
    private javax.swing.JPanel headingPanel;
    private javax.swing.JButton inventoryButton;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JTable jTable1;
    private javax.swing.JLabel lowStockAlertLabel;
    private javax.swing.JLabel lowStockAlertLabel1;
    private javax.swing.JTable lowStockAlertTable;
    private javax.swing.JLabel lowStockAlertsLabel;
    private javax.swing.JLabel mainMenuLabel;
    private javax.swing.JPanel mainMenuPanel;
    private javax.swing.JLabel monthLabel;
    private javax.swing.JPanel monthPanel;
    private javax.swing.JButton newInvoiceButton;
    private javax.swing.JLabel overdueDuesCountLabel;
    private javax.swing.JPanel overdueDuesCountPanel;
    private javax.swing.JPanel overviewPanel;
    private javax.swing.JLabel productLabel;
    private javax.swing.JPanel productPanel;
    private javax.swing.JLabel recentTransactionsLabel;
    private javax.swing.JButton reportButton;
    private javax.swing.JLabel salesLabel;
    private javax.swing.JPanel salesPanel;
    private javax.swing.JLabel suppliersLabel;
    private javax.swing.JPanel suppliersPanel;
    private javax.swing.JLabel systemLabel;
    private javax.swing.JPanel tablePanel;
    private javax.swing.JTable transactionTable;
    private javax.swing.JPanel transactionsAndLowStokcPanel;
    private javax.swing.JLabel userNameLabel;
    // End of variables declaration//GEN-END:variables
}
