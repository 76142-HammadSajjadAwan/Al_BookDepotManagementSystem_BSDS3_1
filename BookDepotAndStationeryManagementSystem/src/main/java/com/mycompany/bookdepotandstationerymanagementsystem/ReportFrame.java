/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotbackend.StylishHeaderHelper;
import com.mycompany.bookdepotbackend.ReportManager;
import com.mycompany.bookdepotbackend.ReceiptPrinter;
import java.time.LocalDate;
import java.sql.SQLException;
import javax.swing.table.DefaultTableModel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import javax.swing.JTable;
/**
 *
 * @author Hammad Sajjad Awan
 */
public class ReportFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(ReportFrame.class.getName());
    private final ReportManager reportManager = new ReportManager();
    private String lastSearchedCustomer = "";
    private boolean lastCustomerExactMatch = false;
    private String lastSearchedSupplier = "";
    private boolean lastSupplierExactMatch = false;
    /**
     * Creates new form ReportFrame
     */
    public ReportFrame() {
        initComponents();
        StylishHeaderHelper.applyToPanel(headingPanel);
        loadReportSummary();
        this.setExtendedState(javax.swing.JFrame.MAXIMIZED_BOTH);
        java.awt.Dimension size = MainPanel.getPreferredSize();
        MainPanel.setPreferredSize(new java.awt.Dimension(size.width, size.height - 80));
        getContentPane().removeAll();
        getContentPane().setBackground(MainPanel.getBackground());
        getContentPane().setLayout(new java.awt.BorderLayout());
        javax.swing.JScrollPane pageScroll = new javax.swing.JScrollPane(MainPanel);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(MainPanel.getBackground());
        pageScroll.getVerticalScrollBar().setUnitIncrement(24);
        getContentPane().add(pageScroll, java.awt.BorderLayout.CENTER);
        Table.setDefaultEditor(Object.class, null);
        Table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    javax.swing.JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    String tier = table.getColumnCount() > 4 ? String.valueOf(table.getValueAt(row, 4)) : "";
                    String firstCol = table.getColumnCount() > 0 ? String.valueOf(table.getValueAt(row, 0)) : "";
                    if ("TOP 5 BEST SELLING".equals(tier)) {
                        c.setBackground(new java.awt.Color(232, 248, 236));
                    } else if ("MINIMUM SELLING".equals(tier)) {
                        c.setBackground(new java.awt.Color(255, 244, 229));
                    } else if ("ALL-TIME TOTAL".equalsIgnoreCase(firstCol)) {
                        c.setBackground(new java.awt.Color(235, 240, 250));
                    } else {
                        c.setBackground(java.awt.Color.WHITE);
                    }
                }
                return c;
            }
        });
        Table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    payDueForSelectedRow();
                }
            }
        });
    }
    
    private void clearReportForm() {
        reportTypeComboBox.setSelectedIndex(0);
        periodComboBox.setSelectedIndex(0);
        fromDateTextField.setText("");
        toDateTextField.setText("");
        lastSearchedCustomer = "";
        lastCustomerExactMatch = false;
        lastSearchedSupplier = "";
        lastSupplierExactMatch = false;
        DefaultTableModel model = (DefaultTableModel) Table.getModel();
        setReportTableHeaders(false);
        model.setRowCount(0);
        loadReportSummary();
    }
       
    private void setReportTableHeaders(boolean isPerformanceReport) {
    String[] headers = isPerformanceReport
            ? new String[]{"Rank", "Product ID", "Product Details", "Total Sales (Rs.)", "Category", "Net Profit (Rs.)"}
            : new String[]{"Date", "Invoice No.", "Party/Description", "Total Amount", "Status", "Balance"};
    DefaultTableModel model = (DefaultTableModel) Table.getModel();
    model.setColumnIdentifiers(headers);
    }
    
    private void payDueForSelectedRow() {
        String type = String.valueOf(reportTypeComboBox.getSelectedItem()).trim();
        boolean supplierDues = "Supplier Dues".equalsIgnoreCase(type);
        boolean customerDues = "Customer Dues".equalsIgnoreCase(type);
        boolean customerLedger = "Customer Ledger".equalsIgnoreCase(type);
        boolean supplierLedger = "Supplier Ledger".equalsIgnoreCase(type);
        if (!supplierDues && !customerDues && !customerLedger && !supplierLedger) {
            return;
        }
        int row = Table.getSelectedRow();
        if (row == -1) {
            return;
        }
        String firstCol = String.valueOf(Table.getValueAt(row, 0)).trim();
        if ("ALL-TIME TOTAL".equalsIgnoreCase(firstCol)) {
            return;
        }
        String invoice = String.valueOf(Table.getValueAt(row, 1)).trim();
        String party = String.valueOf(Table.getValueAt(row, 2)).trim();
        String status = String.valueOf(Table.getValueAt(row, 4)).trim();
        String balance = String.valueOf(Table.getValueAt(row, 5)).trim();

        if (customerLedger && (!invoice.startsWith("S-") || status.startsWith("PAYMENT"))) {
            return;
        }
        if (supplierLedger && (invoice.startsWith("PAY-") || status.startsWith("PAYMENT"))) {
            return;
        }
        try {
            if (new BigDecimal(balance).compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
        } catch (NumberFormatException ignored) {
            return;
        }

        boolean isSupplierSide = supplierDues || supplierLedger;
        String cleanParty = party.contains(" | ") ? party.substring(0, party.indexOf(" | ")).trim() : party;
        String who = isSupplierSide ? "Supplier: " : "Customer: ";
        String prompt = isSupplierSide ? "Enter amount paid now:" : "Enter amount received now:";
        String input = javax.swing.JOptionPane.showInputDialog(
                this,
                who + cleanParty + "\nInvoice: " + invoice + "\nBalance Due: Rs. " + balance + "\n\n" + prompt,
                "Update Payment",
                javax.swing.JOptionPane.QUESTION_MESSAGE);
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        try {
            if (!input.trim().matches("\\d+(\\.\\d{1,2})?")) {
                throw new SQLException("Enter a valid amount. Example: 500 or 500.50");
            }
            BigDecimal amount = new BigDecimal(input.trim());
            if (isSupplierSide) {
                new com.mycompany.bookdepotbackend.PurchaseManager().payDue(invoice, cleanParty, amount);
            } else {
                new com.mycompany.bookdepotbackend.SaleManager().payDue(invoice, amount);
            }
            javax.swing.JOptionPane.showMessageDialog(this, "Payment saved.");
            if (customerLedger && !lastSearchedCustomer.isEmpty()) {
                loadCustomerLedger(lastSearchedCustomer, lastCustomerExactMatch);
            } else if (supplierLedger && !lastSearchedSupplier.isEmpty()) {
                loadSupplierLedger(lastSearchedSupplier, lastSupplierExactMatch);
            } else {
                generateReport();
            }
        } catch (SQLException ex) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Payment Error",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
        }
    }
    
   private void generateReport() {
        try {
            String reportType = String.valueOf(reportTypeComboBox.getSelectedItem()).trim();
            if ("Customer Ledger".equalsIgnoreCase(reportType)) {
                searchAndShowCustomerLedger();
                return;
            }
            if ("Supplier Ledger".equalsIgnoreCase(reportType)) {
                OwnerSecurityDialog securityDialog = new OwnerSecurityDialog(this, true);
                securityDialog.setVisible(true);
                if (!securityDialog.isAuthorized()) {
                    return;
                }
                searchAndShowSupplierLedger();
                return;
            }
            String period = String.valueOf(periodComboBox.getSelectedItem()).trim();
            String fromDate;
            String toDate;
            LocalDate today = LocalDate.now();
            if ("Daily".equalsIgnoreCase(period)) {
                fromDate = today.toString();
                toDate = today.toString();
            } else if ("Weekly".equalsIgnoreCase(period)) {
                fromDate = today.minusDays(6).toString();
                toDate = today.toString();
            } else if ("Monthly".equalsIgnoreCase(period)) {
                fromDate = today.withDayOfMonth(1).toString();
                toDate = today.toString();
            } else if ("Yearly".equalsIgnoreCase(period)) {
                fromDate = today.withDayOfYear(1).toString();
                toDate = today.toString();
            } else {
                fromDate = "";
                toDate = "";
            }
            fromDateTextField.setText(fromDate);
            toDateTextField.setText(toDate);
            String[][] rows = reportManager.getReportRows(reportType, fromDate, toDate);
            setReportTableHeaders("Product Sales Performance".equalsIgnoreCase(reportType));
            DefaultTableModel model = (DefaultTableModel) Table.getModel();
            model.setRowCount(0);
            for (int i = 0; i < rows.length; i++) {
                model.addRow(rows[i]);
            }
            loadReportSummary();
            if (rows.length == 0) {
                javax.swing.JOptionPane.showMessageDialog(
                        this,
                        "No records found for selected report.",
                        "No Records",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Report Validation Error",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }
   
  private void searchAndShowCustomerLedger() throws SQLException {
        Object inputObj = javax.swing.JOptionPane.showInputDialog(
                this,
                "Enter Customer Name (or partial name) to view complete history:",
                "Customer Dues / History Search",
                javax.swing.JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                lastSearchedCustomer);
        if (inputObj == null) {
            return;
        }
        String query = String.valueOf(inputObj).trim();
        if (query.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "Please enter a customer name to search.",
                    "Customer Name Required",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] matches = reportManager.findMatchingCustomers(query);
        if (matches.length == 0) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "No customer record found matching \"" + query + "\".",
                    "No Records Found",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String selectedCustomer = query;
        boolean exactMatch = false;

        if (matches.length == 1) {
            selectedCustomer = matches[0];
            exactMatch = true;
        } else {
            String[] choices = new String[matches.length + 1];
            choices[0] = "All Matching (" + matches.length + " customers)";
            System.arraycopy(matches, 0, choices, 1, matches.length);
            Object picked = javax.swing.JOptionPane.showInputDialog(
                    this,
                    "Multiple customers matched \"" + query + "\". Select one:",
                    "Select Customer",
                    javax.swing.JOptionPane.QUESTION_MESSAGE,
                    null,
                    choices,
                    choices[1]);
            if (picked == null) {
                return;
            }
            String pickedStr = String.valueOf(picked);
            if (!pickedStr.startsWith("All Matching")) {
                selectedCustomer = pickedStr;
                exactMatch = true;
            }
        }

        lastSearchedCustomer = selectedCustomer;
        lastCustomerExactMatch = exactMatch;
        fromDateTextField.setText("");
        toDateTextField.setText("");
        loadCustomerLedger(selectedCustomer, exactMatch);
    }
    
   private void loadCustomerLedger(String customerName, boolean exactMatch) throws SQLException {
        String[][] rows = reportManager.getCustomerLedgerRows(customerName, exactMatch);
        DefaultTableModel model = (DefaultTableModel) Table.getModel();
        model.setRowCount(0);
        for (int i = 0; i < rows.length; i++) {
            model.addRow(rows[i]);
        }
        loadReportSummary();
    }
   
   
   private void searchAndShowSupplierLedger() throws SQLException {
        Object inputObj = javax.swing.JOptionPane.showInputDialog(
                this,
                "Enter Supplier Name (or partial name) to view complete history:",
                "Supplier Ledger / History Search",
                javax.swing.JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                lastSearchedSupplier);
        if (inputObj == null) {
            return;
        }
        String query = String.valueOf(inputObj).trim();
        if (query.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "Please enter a supplier name to search.",
                    "Supplier Name Required",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] matches = reportManager.findMatchingSuppliers(query);
        if (matches.length == 0) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "No supplier record found matching \"" + query + "\".",
                    "No Records Found",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String selectedSupplier = query;
        boolean exactMatch = false;

        if (matches.length == 1) {
            selectedSupplier = matches[0];
            exactMatch = true;
        } else {
            String[] choices = new String[matches.length + 1];
            choices[0] = "All Matching (" + matches.length + " suppliers)";
            System.arraycopy(matches, 0, choices, 1, matches.length);
            Object picked = javax.swing.JOptionPane.showInputDialog(
                    this,
                    "Multiple suppliers matched \"" + query + "\". Select one:",
                    "Select Supplier",
                    javax.swing.JOptionPane.QUESTION_MESSAGE,
                    null,
                    choices,
                    choices[1]);
            if (picked == null) {
                return;
            }
            String pickedStr = String.valueOf(picked);
            if (!pickedStr.startsWith("All Matching")) {
                selectedSupplier = pickedStr;
                exactMatch = true;
            }
        }

        lastSearchedSupplier = selectedSupplier;
        lastSupplierExactMatch = exactMatch;
        fromDateTextField.setText("");
        toDateTextField.setText("");
        loadSupplierLedger(selectedSupplier, exactMatch);
    }
    
    private void loadSupplierLedger(String supplierName, boolean exactMatch) throws SQLException {
        String[][] rows = reportManager.getSupplierLedgerRows(supplierName, exactMatch);
        DefaultTableModel model = (DefaultTableModel) Table.getModel();
        model.setRowCount(0);
        for (int i = 0; i < rows.length; i++) {
            model.addRow(rows[i]);
        }
        loadReportSummary();
    }
    
  private void printCurrentReport() {
        if (Table.getRowCount() == 0) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "Generate a report first. There are no rows to print.",
                    "Nothing To Print",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
            return;
        }
        String reportType = String.valueOf(reportTypeComboBox.getSelectedItem()).trim();
        if (reportType.isEmpty() || reportType.equals("null")) {
            reportType = "Report";
        }
        if ("Customer Ledger".equalsIgnoreCase(reportType) && !lastSearchedCustomer.isEmpty()) {
            reportType = "Customer Ledger - " + lastSearchedCustomer;
        } else if ("Supplier Ledger".equalsIgnoreCase(reportType) && !lastSearchedSupplier.isEmpty()) {
            reportType = "Supplier Ledger - " + lastSearchedSupplier;
        }
        String filePrefix = reportType.replaceAll("[^A-Za-z0-9]+", "_");
        ReceiptPrinter.handleTableReport(this, reportType, filePrefix, Table);
    }
    
  private void loadReportSummary() {
        try {
            BigDecimal[] summary = reportManager.getTodaySummary();
            jLabel55.setText("Rs. " + summary[0].setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel56.setText("Rs. " + summary[1].setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel57.setText("Rs. " + summary[2].setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel58.setText("Rs. " + summary[3].setScale(2, RoundingMode.HALF_UP).toPlainString());
            jLabel62.setText("Rs. " + summary[4].setScale(2, RoundingMode.HALF_UP).toPlainString());
            cashReceivedValueLabel.setText("Rs. " + summary[5].setScale(2, RoundingMode.HALF_UP).toPlainString());
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(
                    this,
                    "Could not load report summary:\n" + e.getMessage(),
                    "Report Error",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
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

        jToolBar1 = new javax.swing.JToolBar();
        jPanel3 = new javax.swing.JPanel();
        jPanel4 = new javax.swing.JPanel();
        jLabel9 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jPanel5 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jPanel6 = new javax.swing.JPanel();
        jLabel10 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jPanel7 = new javax.swing.JPanel();
        jLabel11 = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        jPanel8 = new javax.swing.JPanel();
        jPanel9 = new javax.swing.JPanel();
        jLabel16 = new javax.swing.JLabel();
        jLabel18 = new javax.swing.JLabel();
        jPanel10 = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        jLabel19 = new javax.swing.JLabel();
        jPanel11 = new javax.swing.JPanel();
        jLabel20 = new javax.swing.JLabel();
        jLabel21 = new javax.swing.JLabel();
        jPanel12 = new javax.swing.JPanel();
        jLabel22 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        jPanel13 = new javax.swing.JPanel();
        jPanel14 = new javax.swing.JPanel();
        jLabel24 = new javax.swing.JLabel();
        jLabel25 = new javax.swing.JLabel();
        jPanel15 = new javax.swing.JPanel();
        jLabel4 = new javax.swing.JLabel();
        jLabel26 = new javax.swing.JLabel();
        jPanel16 = new javax.swing.JPanel();
        jLabel27 = new javax.swing.JLabel();
        jLabel28 = new javax.swing.JLabel();
        jPanel17 = new javax.swing.JPanel();
        jLabel29 = new javax.swing.JLabel();
        jLabel30 = new javax.swing.JLabel();
        jPanel18 = new javax.swing.JPanel();
        jPanel19 = new javax.swing.JPanel();
        jLabel31 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        jPanel20 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        jLabel33 = new javax.swing.JLabel();
        jPanel21 = new javax.swing.JPanel();
        jLabel34 = new javax.swing.JLabel();
        jLabel35 = new javax.swing.JLabel();
        jPanel22 = new javax.swing.JPanel();
        jLabel36 = new javax.swing.JLabel();
        jLabel37 = new javax.swing.JLabel();
        jPanel23 = new javax.swing.JPanel();
        jPanel24 = new javax.swing.JPanel();
        jLabel38 = new javax.swing.JLabel();
        jLabel39 = new javax.swing.JLabel();
        jPanel25 = new javax.swing.JPanel();
        jLabel6 = new javax.swing.JLabel();
        jLabel40 = new javax.swing.JLabel();
        jPanel26 = new javax.swing.JPanel();
        jLabel41 = new javax.swing.JLabel();
        jLabel42 = new javax.swing.JLabel();
        jPanel27 = new javax.swing.JPanel();
        jLabel43 = new javax.swing.JLabel();
        jLabel44 = new javax.swing.JLabel();
        jPanel28 = new javax.swing.JPanel();
        jPanel29 = new javax.swing.JPanel();
        jLabel45 = new javax.swing.JLabel();
        jLabel46 = new javax.swing.JLabel();
        jPanel30 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        jLabel47 = new javax.swing.JLabel();
        jPanel31 = new javax.swing.JPanel();
        jLabel48 = new javax.swing.JLabel();
        jLabel49 = new javax.swing.JLabel();
        jPanel32 = new javax.swing.JPanel();
        jLabel50 = new javax.swing.JLabel();
        jLabel51 = new javax.swing.JLabel();
        jRadioButton1 = new javax.swing.JRadioButton();
        jPanel38 = new javax.swing.JPanel();
        MainPanel = new javax.swing.JPanel();
        headingPanel = new javax.swing.JPanel();
        badrLabel = new javax.swing.JLabel();
        reportsLabel = new javax.swing.JLabel();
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
        jScrollPane1 = new javax.swing.JScrollPane();
        Table = new javax.swing.JTable();
        DataPanel = (new javax.swing.JPanel() {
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
        reportTypeLabel = new javax.swing.JLabel();
        reportTypeComboBox = new javax.swing.JComboBox<>();
        periodLabel = new javax.swing.JLabel();
        periodComboBox = new javax.swing.JComboBox<>();
        fromDateLabel = new javax.swing.JLabel();
        fromDateTextField = new javax.swing.JTextField();
        toDateLabel = new javax.swing.JLabel();
        toDateTextField = new javax.swing.JTextField();
        generateButton = new javax.swing.JButton();
        btnPrintReport = new javax.swing.JButton();
        clearButton = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        todaySalesPanel = (new javax.swing.JPanel() {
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
        jLabel8 = new javax.swing.JLabel();
        jLabel55 = new javax.swing.JLabel();
        jLabel17 = new javax.swing.JLabel();
        todayPurchasePanel = (new javax.swing.JPanel() {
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
        jLabel52 = new javax.swing.JLabel();
        jLabel56 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        netProfitPanel = (new javax.swing.JPanel() {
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
        jLabel53 = new javax.swing.JLabel();
        jLabel57 = new javax.swing.JLabel();
        jLabel59 = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        supplierDuesPanel1 = (new javax.swing.JPanel() {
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
        Label61 = new javax.swing.JLabel();
        jLabel62 = new javax.swing.JLabel();
        jLabel63 = new javax.swing.JLabel();
        supplierDuesPanel = (new javax.swing.JPanel() {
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
        jLabel54 = new javax.swing.JLabel();
        jLabel58 = new javax.swing.JLabel();
        jLabel60 = new javax.swing.JLabel();
        supplierDuesPanel3 = (new javax.swing.JPanel() {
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
        CashReceivedLabel = new javax.swing.JLabel();
        cashReceivedValueLabel = new javax.swing.JLabel();
        jLabel67 = new javax.swing.JLabel();

        jToolBar1.setRollover(true);

        jPanel3.setBackground(new java.awt.Color(245, 242, 232));
        jPanel3.setLayout(new java.awt.GridLayout(1, 0));

        jPanel4.setBackground(new java.awt.Color(245, 242, 232));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(0, 0, 102));
        jLabel9.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel9.setText("Total Items");

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(0, 0, 0));
        jLabel12.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel12.setText("0");

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel9, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel3.add(jPanel4);

        jPanel5.setBackground(new java.awt.Color(245, 242, 232));
        jPanel5.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 0, 102));
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("Total Values (Rs.)");

        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(0, 0, 0));
        jLabel13.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel13.setText("Rs. 0");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel13, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel3.add(jPanel5);

        jPanel6.setBackground(new java.awt.Color(245, 242, 232));
        jPanel6.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(0, 0, 102));
        jLabel10.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel10.setText("Low Stock");

        jLabel14.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel14.setForeground(new java.awt.Color(0, 0, 0));
        jLabel14.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel14.setText("0");

        javax.swing.GroupLayout jPanel6Layout = new javax.swing.GroupLayout(jPanel6);
        jPanel6.setLayout(jPanel6Layout);
        jPanel6Layout.setHorizontalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel6Layout.setVerticalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel3.add(jPanel6);

        jPanel7.setBackground(new java.awt.Color(245, 242, 232));
        jPanel7.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(0, 0, 102));
        jLabel11.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel11.setText("Total Items");

        jLabel15.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel15.setForeground(new java.awt.Color(0, 0, 0));
        jLabel15.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel15.setText("0");

        javax.swing.GroupLayout jPanel7Layout = new javax.swing.GroupLayout(jPanel7);
        jPanel7.setLayout(jPanel7Layout);
        jPanel7Layout.setHorizontalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel15, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel7Layout.setVerticalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel15, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel3.add(jPanel7);

        jPanel8.setBackground(new java.awt.Color(245, 242, 232));
        jPanel8.setLayout(new java.awt.GridLayout(1, 0));

        jPanel9.setBackground(new java.awt.Color(245, 242, 232));
        jPanel9.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel16.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel16.setForeground(new java.awt.Color(0, 0, 102));
        jLabel16.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel16.setText("Total Items");

        jLabel18.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel18.setForeground(new java.awt.Color(0, 0, 0));
        jLabel18.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel18.setText("0");

        javax.swing.GroupLayout jPanel9Layout = new javax.swing.GroupLayout(jPanel9);
        jPanel9.setLayout(jPanel9Layout);
        jPanel9Layout.setHorizontalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel16, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel18, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel9Layout.setVerticalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel16, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel18, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel8.add(jPanel9);

        jPanel10.setBackground(new java.awt.Color(245, 242, 232));
        jPanel10.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(0, 0, 102));
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("Total Values (Rs.)");

        jLabel19.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel19.setForeground(new java.awt.Color(0, 0, 0));
        jLabel19.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel19.setText("Rs. 0");

        javax.swing.GroupLayout jPanel10Layout = new javax.swing.GroupLayout(jPanel10);
        jPanel10.setLayout(jPanel10Layout);
        jPanel10Layout.setHorizontalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel3, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel19, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel10Layout.setVerticalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel19, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel8.add(jPanel10);

        jPanel11.setBackground(new java.awt.Color(245, 242, 232));
        jPanel11.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel20.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel20.setForeground(new java.awt.Color(0, 0, 102));
        jLabel20.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel20.setText("Low Stock");

        jLabel21.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel21.setForeground(new java.awt.Color(0, 0, 0));
        jLabel21.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel21.setText("0");

        javax.swing.GroupLayout jPanel11Layout = new javax.swing.GroupLayout(jPanel11);
        jPanel11.setLayout(jPanel11Layout);
        jPanel11Layout.setHorizontalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel20, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel21, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel11Layout.setVerticalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addComponent(jLabel20, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel21, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel8.add(jPanel11);

        jPanel12.setBackground(new java.awt.Color(245, 242, 232));
        jPanel12.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel22.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel22.setForeground(new java.awt.Color(0, 0, 102));
        jLabel22.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel22.setText("Total Items");

        jLabel23.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel23.setForeground(new java.awt.Color(0, 0, 0));
        jLabel23.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel23.setText("0");

        javax.swing.GroupLayout jPanel12Layout = new javax.swing.GroupLayout(jPanel12);
        jPanel12.setLayout(jPanel12Layout);
        jPanel12Layout.setHorizontalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel22, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel23, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel12Layout.setVerticalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addComponent(jLabel22, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel23, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel8.add(jPanel12);

        jPanel13.setBackground(new java.awt.Color(245, 242, 232));
        jPanel13.setLayout(new java.awt.GridLayout(1, 0));

        jPanel14.setBackground(new java.awt.Color(245, 242, 232));
        jPanel14.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel24.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel24.setForeground(new java.awt.Color(0, 0, 102));
        jLabel24.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel24.setText("Total Items");

        jLabel25.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel25.setForeground(new java.awt.Color(0, 0, 0));
        jLabel25.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel25.setText("0");

        javax.swing.GroupLayout jPanel14Layout = new javax.swing.GroupLayout(jPanel14);
        jPanel14.setLayout(jPanel14Layout);
        jPanel14Layout.setHorizontalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel14Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel24, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel25, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel14Layout.setVerticalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel14Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel24, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel25, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel13.add(jPanel14);

        jPanel15.setBackground(new java.awt.Color(245, 242, 232));
        jPanel15.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(0, 0, 102));
        jLabel4.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel4.setText("Total Values (Rs.)");

        jLabel26.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel26.setForeground(new java.awt.Color(0, 0, 0));
        jLabel26.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel26.setText("Rs. 0");

        javax.swing.GroupLayout jPanel15Layout = new javax.swing.GroupLayout(jPanel15);
        jPanel15.setLayout(jPanel15Layout);
        jPanel15Layout.setHorizontalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel4, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel26, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel15Layout.setVerticalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel26, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel13.add(jPanel15);

        jPanel16.setBackground(new java.awt.Color(245, 242, 232));
        jPanel16.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel27.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel27.setForeground(new java.awt.Color(0, 0, 102));
        jLabel27.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel27.setText("Low Stock");

        jLabel28.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel28.setForeground(new java.awt.Color(0, 0, 0));
        jLabel28.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel28.setText("0");

        javax.swing.GroupLayout jPanel16Layout = new javax.swing.GroupLayout(jPanel16);
        jPanel16.setLayout(jPanel16Layout);
        jPanel16Layout.setHorizontalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel16Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel27, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel28, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel16Layout.setVerticalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel16Layout.createSequentialGroup()
                .addComponent(jLabel27, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel28, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel13.add(jPanel16);

        jPanel17.setBackground(new java.awt.Color(245, 242, 232));
        jPanel17.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel29.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel29.setForeground(new java.awt.Color(0, 0, 102));
        jLabel29.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel29.setText("Total Items");

        jLabel30.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel30.setForeground(new java.awt.Color(0, 0, 0));
        jLabel30.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel30.setText("0");

        javax.swing.GroupLayout jPanel17Layout = new javax.swing.GroupLayout(jPanel17);
        jPanel17.setLayout(jPanel17Layout);
        jPanel17Layout.setHorizontalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel29, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel30, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel17Layout.setVerticalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addComponent(jLabel29, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel30, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel13.add(jPanel17);

        jPanel18.setBackground(new java.awt.Color(245, 242, 232));
        jPanel18.setLayout(new java.awt.GridLayout(1, 0));

        jPanel19.setBackground(new java.awt.Color(245, 242, 232));
        jPanel19.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel31.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel31.setForeground(new java.awt.Color(0, 0, 102));
        jLabel31.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel31.setText("Total Items");

        jLabel32.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel32.setForeground(new java.awt.Color(0, 0, 0));
        jLabel32.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel32.setText("0");

        javax.swing.GroupLayout jPanel19Layout = new javax.swing.GroupLayout(jPanel19);
        jPanel19.setLayout(jPanel19Layout);
        jPanel19Layout.setHorizontalGroup(
            jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel19Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel31, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel32, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel19Layout.setVerticalGroup(
            jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel19Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel31, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel32, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel18.add(jPanel19);

        jPanel20.setBackground(new java.awt.Color(245, 242, 232));
        jPanel20.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(0, 0, 102));
        jLabel5.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel5.setText("Total Values (Rs.)");

        jLabel33.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel33.setForeground(new java.awt.Color(0, 0, 0));
        jLabel33.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel33.setText("Rs. 0");

        javax.swing.GroupLayout jPanel20Layout = new javax.swing.GroupLayout(jPanel20);
        jPanel20.setLayout(jPanel20Layout);
        jPanel20Layout.setHorizontalGroup(
            jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel20Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel5, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel33, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel20Layout.setVerticalGroup(
            jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel20Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel33, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel18.add(jPanel20);

        jPanel21.setBackground(new java.awt.Color(245, 242, 232));
        jPanel21.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel34.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel34.setForeground(new java.awt.Color(0, 0, 102));
        jLabel34.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel34.setText("Low Stock");

        jLabel35.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel35.setForeground(new java.awt.Color(0, 0, 0));
        jLabel35.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel35.setText("0");

        javax.swing.GroupLayout jPanel21Layout = new javax.swing.GroupLayout(jPanel21);
        jPanel21.setLayout(jPanel21Layout);
        jPanel21Layout.setHorizontalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel21Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel34, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel35, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel21Layout.setVerticalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel21Layout.createSequentialGroup()
                .addComponent(jLabel34, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel35, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel18.add(jPanel21);

        jPanel22.setBackground(new java.awt.Color(245, 242, 232));
        jPanel22.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel36.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel36.setForeground(new java.awt.Color(0, 0, 102));
        jLabel36.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel36.setText("Total Items");

        jLabel37.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel37.setForeground(new java.awt.Color(0, 0, 0));
        jLabel37.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel37.setText("0");

        javax.swing.GroupLayout jPanel22Layout = new javax.swing.GroupLayout(jPanel22);
        jPanel22.setLayout(jPanel22Layout);
        jPanel22Layout.setHorizontalGroup(
            jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel22Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel36, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel37, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel22Layout.setVerticalGroup(
            jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel22Layout.createSequentialGroup()
                .addComponent(jLabel36, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel37, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel18.add(jPanel22);

        jPanel13.add(jPanel18);

        jPanel23.setBackground(new java.awt.Color(245, 242, 232));
        jPanel23.setLayout(new java.awt.GridLayout(1, 0));

        jPanel24.setBackground(new java.awt.Color(245, 242, 232));
        jPanel24.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel38.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel38.setForeground(new java.awt.Color(0, 0, 102));
        jLabel38.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel38.setText("Total Items");

        jLabel39.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel39.setForeground(new java.awt.Color(0, 0, 0));
        jLabel39.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel39.setText("0");

        javax.swing.GroupLayout jPanel24Layout = new javax.swing.GroupLayout(jPanel24);
        jPanel24.setLayout(jPanel24Layout);
        jPanel24Layout.setHorizontalGroup(
            jPanel24Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel24Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel24Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel38, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel39, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel24Layout.setVerticalGroup(
            jPanel24Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel24Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel38, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel39, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel23.add(jPanel24);

        jPanel25.setBackground(new java.awt.Color(245, 242, 232));
        jPanel25.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(0, 0, 102));
        jLabel6.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel6.setText("Total Values (Rs.)");

        jLabel40.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel40.setForeground(new java.awt.Color(0, 0, 0));
        jLabel40.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel40.setText("Rs. 0");

        javax.swing.GroupLayout jPanel25Layout = new javax.swing.GroupLayout(jPanel25);
        jPanel25.setLayout(jPanel25Layout);
        jPanel25Layout.setHorizontalGroup(
            jPanel25Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel25Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel25Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel6, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel40, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel25Layout.setVerticalGroup(
            jPanel25Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel25Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel40, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel23.add(jPanel25);

        jPanel26.setBackground(new java.awt.Color(245, 242, 232));
        jPanel26.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel41.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel41.setForeground(new java.awt.Color(0, 0, 102));
        jLabel41.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel41.setText("Low Stock");

        jLabel42.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel42.setForeground(new java.awt.Color(0, 0, 0));
        jLabel42.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel42.setText("0");

        javax.swing.GroupLayout jPanel26Layout = new javax.swing.GroupLayout(jPanel26);
        jPanel26.setLayout(jPanel26Layout);
        jPanel26Layout.setHorizontalGroup(
            jPanel26Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel26Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel26Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel41, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel42, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel26Layout.setVerticalGroup(
            jPanel26Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel26Layout.createSequentialGroup()
                .addComponent(jLabel41, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel42, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel23.add(jPanel26);

        jPanel27.setBackground(new java.awt.Color(245, 242, 232));
        jPanel27.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel43.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel43.setForeground(new java.awt.Color(0, 0, 102));
        jLabel43.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel43.setText("Total Items");

        jLabel44.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel44.setForeground(new java.awt.Color(0, 0, 0));
        jLabel44.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel44.setText("0");

        javax.swing.GroupLayout jPanel27Layout = new javax.swing.GroupLayout(jPanel27);
        jPanel27.setLayout(jPanel27Layout);
        jPanel27Layout.setHorizontalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel27Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel43, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel44, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel27Layout.setVerticalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel27Layout.createSequentialGroup()
                .addComponent(jLabel43, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel44, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel23.add(jPanel27);

        jPanel13.add(jPanel23);

        jPanel28.setBackground(new java.awt.Color(245, 242, 232));
        jPanel28.setLayout(new java.awt.GridLayout(1, 0));

        jPanel29.setBackground(new java.awt.Color(245, 242, 232));
        jPanel29.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel45.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel45.setForeground(new java.awt.Color(0, 0, 102));
        jLabel45.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel45.setText("Total Items");

        jLabel46.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel46.setForeground(new java.awt.Color(0, 0, 0));
        jLabel46.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel46.setText("0");

        javax.swing.GroupLayout jPanel29Layout = new javax.swing.GroupLayout(jPanel29);
        jPanel29.setLayout(jPanel29Layout);
        jPanel29Layout.setHorizontalGroup(
            jPanel29Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel29Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel29Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel45, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel46, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel29Layout.setVerticalGroup(
            jPanel29Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel29Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel45, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel46, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel28.add(jPanel29);

        jPanel30.setBackground(new java.awt.Color(245, 242, 232));
        jPanel30.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(0, 0, 102));
        jLabel7.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel7.setText("Total Values (Rs.)");

        jLabel47.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel47.setForeground(new java.awt.Color(0, 0, 0));
        jLabel47.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel47.setText("Rs. 0");

        javax.swing.GroupLayout jPanel30Layout = new javax.swing.GroupLayout(jPanel30);
        jPanel30.setLayout(jPanel30Layout);
        jPanel30Layout.setHorizontalGroup(
            jPanel30Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel30Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel30Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel7, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel47, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel30Layout.setVerticalGroup(
            jPanel30Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel30Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel47, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel28.add(jPanel30);

        jPanel31.setBackground(new java.awt.Color(245, 242, 232));
        jPanel31.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel48.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel48.setForeground(new java.awt.Color(0, 0, 102));
        jLabel48.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel48.setText("Low Stock");

        jLabel49.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel49.setForeground(new java.awt.Color(0, 0, 0));
        jLabel49.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel49.setText("0");

        javax.swing.GroupLayout jPanel31Layout = new javax.swing.GroupLayout(jPanel31);
        jPanel31.setLayout(jPanel31Layout);
        jPanel31Layout.setHorizontalGroup(
            jPanel31Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel31Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel31Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel48, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel49, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel31Layout.setVerticalGroup(
            jPanel31Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel31Layout.createSequentialGroup()
                .addComponent(jLabel48, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel49, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel28.add(jPanel31);

        jPanel32.setBackground(new java.awt.Color(245, 242, 232));
        jPanel32.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 102)));

        jLabel50.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel50.setForeground(new java.awt.Color(0, 0, 102));
        jLabel50.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel50.setText("Total Items");

        jLabel51.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel51.setForeground(new java.awt.Color(0, 0, 0));
        jLabel51.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel51.setText("0");

        javax.swing.GroupLayout jPanel32Layout = new javax.swing.GroupLayout(jPanel32);
        jPanel32.setLayout(jPanel32Layout);
        jPanel32Layout.setHorizontalGroup(
            jPanel32Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel32Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel32Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel50, javax.swing.GroupLayout.DEFAULT_SIZE, 245, Short.MAX_VALUE)
                    .addComponent(jLabel51, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel32Layout.setVerticalGroup(
            jPanel32Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel32Layout.createSequentialGroup()
                .addComponent(jLabel50, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel51, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel28.add(jPanel32);

        jPanel13.add(jPanel28);

        jPanel8.add(jPanel13);

        jPanel3.add(jPanel8);

        jToolBar1.add(jPanel3);

        jRadioButton1.setText("jRadioButton1");

        javax.swing.GroupLayout jPanel38Layout = new javax.swing.GroupLayout(jPanel38);
        jPanel38.setLayout(jPanel38Layout);
        jPanel38Layout.setHorizontalGroup(
            jPanel38Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 100, Short.MAX_VALUE)
        );
        jPanel38Layout.setVerticalGroup(
            jPanel38Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 100, Short.MAX_VALUE)
        );

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("AL-BADR BOOK DEPOT");

        MainPanel.setBackground(new java.awt.Color(245, 242, 232));
        MainPanel.setPreferredSize(new java.awt.Dimension(1000, 795));

        headingPanel.setBackground(new java.awt.Color(0, 0, 102));
        headingPanel.setPreferredSize(new java.awt.Dimension(1096, 74));

        badrLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        badrLabel.setForeground(new java.awt.Color(255, 255, 255));
        badrLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        badrLabel.setText("AL-BADR BOOK DEPOT");

        reportsLabel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        reportsLabel.setForeground(new java.awt.Color(232, 168, 56));
        reportsLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        reportsLabel.setText("Reports And Business Analytics");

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
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(backButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(reportsLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(badrLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 888, Short.MAX_VALUE))
                .addGap(153, 153, 153))
        );
        headingPanelLayout.setVerticalGroup(
            headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headingPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(headingPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(badrLabel)
                    .addComponent(backButton, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(reportsLabel)
                .addContainerGap(13, Short.MAX_VALUE))
        );

        Panel.setBackground(new java.awt.Color(245, 242, 232));
        Panel.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        Table.setBackground(new java.awt.Color(255, 255, 255));
        Table.setForeground(new java.awt.Color(0, 0, 0));
        Table.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Date", "Invoice No.", "Party/Description", "Total Amount", "Status", "Balance"
            }
        ));
        Table.setRowHeight(23);
        Table.setRowSelectionAllowed(false);
        Table.setSelectionBackground(new java.awt.Color(232, 168, 56));
        Table.setSelectionForeground(new java.awt.Color(0, 0, 102));
        Table.setRowSelectionAllowed(true);
        Table.setColumnSelectionAllowed(false);
        Table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        Table.setSelectionBackground(new java.awt.Color(235, 175, 52));
        Table.setSelectionForeground(new java.awt.Color(0, 0, 102));

        Table.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            {
                setOpaque(true);
            }
            @Override
            public java.awt.Component getTableCellRendererComponent(javax.swing.JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setBackground(new java.awt.Color(0, 0, 102));   // header dark navy
                setForeground(java.awt.Color.WHITE);            // header text white
                setFont(getFont().deriveFont(java.awt.Font.BOLD));
                setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8));
                return this;
            }
        });

        Table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            {
                setOpaque(true);
            }
            @Override
            public java.awt.Component getTableCellRendererComponent(javax.swing.JTable t, Object v, boolean isSelected, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, isSelected, f, r, c);
                Object firstCol = t.getValueAt(r, 0);
                boolean isTotalRow = firstCol != null
                && "ALL-TIME TOTAL".equalsIgnoreCase(firstCol.toString().trim());

                if (isSelected) {
                    setBackground(new java.awt.Color(235, 175, 52)); // Dashboard jaisa selection highlight
                    setForeground(new java.awt.Color(0, 0, 102));    // dark navy text
                    setFont(getFont().deriveFont(isTotalRow ? java.awt.Font.BOLD : java.awt.Font.PLAIN));
                } else if (isTotalRow) {
                    setBackground(new java.awt.Color(255, 243, 205)); // soft gold highlight for total row
                    setForeground(new java.awt.Color(0, 0, 102));
                    setFont(getFont().deriveFont(java.awt.Font.BOLD));
                } else {
                    setBackground(r % 2 == 0 ? java.awt.Color.WHITE : new java.awt.Color(245, 247, 252));
                    setForeground(java.awt.Color.DARK_GRAY);
                    setFont(getFont().deriveFont(java.awt.Font.PLAIN));
                }
                setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return this;
            }
        });
        jScrollPane1.setViewportView(Table);

        DataPanel.setBackground(new java.awt.Color(255, 255, 255));
        DataPanel.setOpaque(false);

        reportTypeLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        reportTypeLabel.setForeground(new java.awt.Color(0, 0, 102));
        reportTypeLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        reportTypeLabel.setText("Report Type");

        reportTypeComboBox.setBackground(new java.awt.Color(255, 255, 255));
        reportTypeComboBox.setForeground(new java.awt.Color(0, 0, 0));
        reportTypeComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Sales Report", "Purchase Report", "Supplier Dues", "Customer Dues", "Low Stock Alert", "Payment History", "Customer Ledger", "Supplier Ledger", "Product Sales Performance" }));
        reportTypeComboBox.setBorder(null);
        reportTypeComboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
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
        reportTypeComboBox.setBackground(java.awt.Color.WHITE);
        reportTypeComboBox.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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

    periodLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    periodLabel.setForeground(new java.awt.Color(0, 0, 102));
    periodLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    periodLabel.setText("Period");

    periodComboBox.setBackground(new java.awt.Color(255, 255, 255));
    periodComboBox.setForeground(new java.awt.Color(0, 0, 0));
    periodComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Daily", "Weekly", "Monthly", "Yearly", "All Time" }));
    periodComboBox.setBorder(null);
    periodComboBox.setPreferredSize(new java.awt.Dimension(120, 22));
    periodComboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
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
    periodComboBox.setBackground(java.awt.Color.WHITE);
    periodComboBox.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
periodComboBox.addActionListener(this::periodComboBoxActionPerformed);

fromDateLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
fromDateLabel.setForeground(new java.awt.Color(0, 0, 102));
fromDateLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
fromDateLabel.setText("From Date");

fromDateTextField.setBackground(new java.awt.Color(255, 255, 255));
fromDateTextField.setForeground(new java.awt.Color(0, 0, 0));
fromDateTextField.setBorder(null);
fromDateTextField.setOpaque(false);
fromDateTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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
    fromDateTextField.addActionListener(this::fromDateTextFieldActionPerformed);

    toDateLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    toDateLabel.setForeground(new java.awt.Color(0, 0, 102));
    toDateLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    toDateLabel.setText("To Date");

    toDateTextField.setBackground(new java.awt.Color(255, 255, 255));
    toDateTextField.setForeground(new java.awt.Color(0, 0, 0));
    toDateTextField.setBorder(null);
    toDateTextField.setOpaque(false);
    toDateTextField.setBorder(javax.swing.BorderFactory.createCompoundBorder(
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

generateButton.setBackground(new java.awt.Color(0, 0, 102));
generateButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
generateButton.setForeground(new java.awt.Color(255, 255, 255));
generateButton.setText("Generate Report");
generateButton.setBorder(null);
generateButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    generateButton.setOpaque(false);
    generateButton.setBorderPainted(false);
    generateButton.setFocusPainted(false);
    generateButton.setRolloverEnabled(true);
    generateButton.setBackground(new java.awt.Color(0, 0, 102));
    generateButton.setForeground(new java.awt.Color(255, 255, 255));
    generateButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    generateButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    generateButton.addActionListener(this::generateButtonActionPerformed);

    btnPrintReport.setBackground(new java.awt.Color(0, 0, 102));
    btnPrintReport.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    btnPrintReport.setForeground(new java.awt.Color(255, 255, 255));
    btnPrintReport.setText("Print Report");
    btnPrintReport.setBorder(null);
    btnPrintReport.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    btnPrintReport.setOpaque(false);
    btnPrintReport.setBorderPainted(false);
    btnPrintReport.setFocusPainted(false);
    btnPrintReport.setRolloverEnabled(true);
    btnPrintReport.setBackground(new java.awt.Color(0, 0, 102));
    btnPrintReport.setForeground(new java.awt.Color(255, 255, 255));
    btnPrintReport.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    btnPrintReport.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    btnPrintReport.addActionListener(this::btnPrintReportActionPerformed);

    clearButton.setBackground(new java.awt.Color(0, 0, 102));
    clearButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    clearButton.setForeground(new java.awt.Color(255, 255, 255));
    clearButton.setText("Clear/Reset");
    clearButton.setBorder(null);
    clearButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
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
    clearButton.setOpaque(false);
    clearButton.setBorderPainted(false);
    clearButton.setContentAreaFilled(false);
    clearButton.setFocusPainted(false);
    clearButton.setRolloverEnabled(true);
    clearButton.setForeground(new java.awt.Color(0, 0, 102));
    clearButton.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
    clearButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    clearButton.addActionListener(this::clearButtonActionPerformed);

    javax.swing.GroupLayout DataPanelLayout = new javax.swing.GroupLayout(DataPanel);
    DataPanel.setLayout(DataPanelLayout);
    DataPanelLayout.setHorizontalGroup(
        DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(DataPanelLayout.createSequentialGroup()
            .addGap(17, 17, 17)
            .addGroup(DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addGroup(DataPanelLayout.createSequentialGroup()
                    .addComponent(reportTypeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(53, 53, 53)
                    .addComponent(periodLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(51, 51, 51))
                .addGroup(DataPanelLayout.createSequentialGroup()
                    .addComponent(reportTypeComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(periodComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)))
            .addGroup(DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(fromDateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 131, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(fromDateLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGap(6, 6, 6)
            .addGroup(DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(DataPanelLayout.createSequentialGroup()
                    .addComponent(toDateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(18, 18, 18)
                    .addComponent(generateButton, javax.swing.GroupLayout.PREFERRED_SIZE, 156, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(18, 18, 18)
                    .addComponent(btnPrintReport, javax.swing.GroupLayout.PREFERRED_SIZE, 133, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(18, 18, 18)
                    .addComponent(clearButton, javax.swing.GroupLayout.PREFERRED_SIZE, 137, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addComponent(toDateLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(22, Short.MAX_VALUE))
    );
    DataPanelLayout.setVerticalGroup(
        DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(DataPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(reportTypeLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(periodLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(fromDateLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(toDateLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(DataPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(reportTypeComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(periodComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(fromDateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(toDateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(generateButton, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnPrintReport, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(clearButton, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(21, Short.MAX_VALUE))
    );

    jPanel1.setBackground(new java.awt.Color(245, 242, 232));
    jPanel1.setLayout(new java.awt.GridLayout(1, 3, 100, 0));

    todaySalesPanel.setBackground(new java.awt.Color(255, 255, 255));
    todaySalesPanel.setOpaque(false);
    todaySalesPanel.setPreferredSize(new java.awt.Dimension(316, 100));

    jLabel8.setBackground(new java.awt.Color(85, 85, 85));
    jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    jLabel8.setForeground(new java.awt.Color(85, 85, 85));
    jLabel8.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel8.setText("Today Sales");

    jLabel55.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    jLabel55.setForeground(new java.awt.Color(0, 0, 102));
    jLabel55.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel55.setText("Rs.0");

    jLabel17.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel17.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-today-32.png"))); // NOI18N

    javax.swing.GroupLayout todaySalesPanelLayout = new javax.swing.GroupLayout(todaySalesPanel);
    todaySalesPanel.setLayout(todaySalesPanelLayout);
    todaySalesPanelLayout.setHorizontalGroup(
        todaySalesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, todaySalesPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel17, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(todaySalesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addComponent(jLabel8, javax.swing.GroupLayout.DEFAULT_SIZE, 161, Short.MAX_VALUE)
                .addComponent(jLabel55, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addContainerGap(39, Short.MAX_VALUE))
    );
    todaySalesPanelLayout.setVerticalGroup(
        todaySalesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(todaySalesPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addGroup(todaySalesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                .addComponent(jLabel17, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, todaySalesPanelLayout.createSequentialGroup()
                    .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(jLabel55)
                    .addGap(0, 9, Short.MAX_VALUE)))
            .addContainerGap(17, Short.MAX_VALUE))
    );

    jPanel1.add(todaySalesPanel);

    todayPurchasePanel.setBackground(new java.awt.Color(255, 255, 255));
    todayPurchasePanel.setOpaque(false);
    todayPurchasePanel.setPreferredSize(new java.awt.Dimension(224, 100));

    jLabel52.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    jLabel52.setForeground(new java.awt.Color(85, 85, 85));
    jLabel52.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    jLabel52.setText("Today Purchases");

    jLabel56.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    jLabel56.setForeground(new java.awt.Color(0, 0, 102));
    jLabel56.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    jLabel56.setText("Rs.0");

    jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-today-purchases-32.png"))); // NOI18N

    javax.swing.GroupLayout todayPurchasePanelLayout = new javax.swing.GroupLayout(todayPurchasePanel);
    todayPurchasePanel.setLayout(todayPurchasePanelLayout);
    todayPurchasePanelLayout.setHorizontalGroup(
        todayPurchasePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, todayPurchasePanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(todayPurchasePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addComponent(jLabel56, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel52, javax.swing.GroupLayout.DEFAULT_SIZE, 224, Short.MAX_VALUE))
            .addContainerGap())
    );
    todayPurchasePanelLayout.setVerticalGroup(
        todayPurchasePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(todayPurchasePanelLayout.createSequentialGroup()
            .addGroup(todayPurchasePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(todayPurchasePanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGroup(todayPurchasePanelLayout.createSequentialGroup()
                    .addComponent(jLabel52, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(jLabel56)
                    .addGap(0, 23, Short.MAX_VALUE)))
            .addContainerGap(9, Short.MAX_VALUE))
    );

    jPanel1.add(todayPurchasePanel);

    netProfitPanel.setBackground(new java.awt.Color(255, 255, 255));
    netProfitPanel.setOpaque(false);
    netProfitPanel.setPreferredSize(new java.awt.Dimension(224, 100));

    jLabel53.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    jLabel53.setForeground(new java.awt.Color(85, 85, 85));
    jLabel53.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel53.setText("Net Profit");

    jLabel57.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    jLabel57.setForeground(new java.awt.Color(0, 0, 102));
    jLabel57.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel57.setText("Rs.0");

    jLabel59.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel59.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-month-32.png"))); // NOI18N

    javax.swing.GroupLayout netProfitPanelLayout = new javax.swing.GroupLayout(netProfitPanel);
    netProfitPanel.setLayout(netProfitPanelLayout);
    netProfitPanelLayout.setHorizontalGroup(
        netProfitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, netProfitPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel59, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(netProfitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addComponent(jLabel57, javax.swing.GroupLayout.PREFERRED_SIZE, 212, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(netProfitPanelLayout.createSequentialGroup()
                    .addComponent(jLabel53, javax.swing.GroupLayout.DEFAULT_SIZE, 218, Short.MAX_VALUE)
                    .addGap(6, 6, 6)))
            .addGap(10, 10, 10))
    );
    netProfitPanelLayout.setVerticalGroup(
        netProfitPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(netProfitPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel53, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jLabel57)
            .addContainerGap(32, Short.MAX_VALUE))
        .addComponent(jLabel59, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );

    jPanel1.add(netProfitPanel);

    jPanel2.setBackground(new java.awt.Color(245, 242, 232));
    jPanel2.setLayout(new java.awt.GridLayout(1, 3, 100, 0));

    supplierDuesPanel1.setBackground(new java.awt.Color(255, 255, 255));
    supplierDuesPanel1.setOpaque(false);
    supplierDuesPanel1.setPreferredSize(new java.awt.Dimension(226, 100));

    Label61.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    Label61.setForeground(new java.awt.Color(0, 0, 102));
    Label61.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    Label61.setText("Customer Dues");

    jLabel62.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    jLabel62.setForeground(new java.awt.Color(0, 0, 0));
    jLabel62.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel62.setText("Rs.0");

    jLabel63.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel63.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-customer-dues-32.png"))); // NOI18N

    javax.swing.GroupLayout supplierDuesPanel1Layout = new javax.swing.GroupLayout(supplierDuesPanel1);
    supplierDuesPanel1.setLayout(supplierDuesPanel1Layout);
    supplierDuesPanel1Layout.setHorizontalGroup(
        supplierDuesPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, supplierDuesPanel1Layout.createSequentialGroup()
            .addGap(20, 20, 20)
            .addComponent(jLabel63, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addGroup(supplierDuesPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addComponent(Label61, javax.swing.GroupLayout.DEFAULT_SIZE, 203, Short.MAX_VALUE)
                .addComponent(jLabel62, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addContainerGap(21, Short.MAX_VALUE))
    );
    supplierDuesPanel1Layout.setVerticalGroup(
        supplierDuesPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(supplierDuesPanel1Layout.createSequentialGroup()
            .addComponent(Label61, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jLabel62)
            .addContainerGap(32, Short.MAX_VALUE))
        .addComponent(jLabel63, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );

    jPanel2.add(supplierDuesPanel1);

    supplierDuesPanel.setBackground(new java.awt.Color(255, 255, 255));
    supplierDuesPanel.setOpaque(false);
    supplierDuesPanel.setPreferredSize(new java.awt.Dimension(226, 100));

    jLabel54.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    jLabel54.setForeground(new java.awt.Color(0, 0, 102));
    jLabel54.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    jLabel54.setText("Supplier Dues");

    jLabel58.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    jLabel58.setForeground(new java.awt.Color(0, 0, 0));
    jLabel58.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    jLabel58.setText("Rs.0");

    jLabel60.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel60.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-suppliers-32.png"))); // NOI18N

    javax.swing.GroupLayout supplierDuesPanelLayout = new javax.swing.GroupLayout(supplierDuesPanel);
    supplierDuesPanel.setLayout(supplierDuesPanelLayout);
    supplierDuesPanelLayout.setHorizontalGroup(
        supplierDuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, supplierDuesPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel60, javax.swing.GroupLayout.DEFAULT_SIZE, 53, Short.MAX_VALUE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addGroup(supplierDuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                .addComponent(jLabel54, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)
                .addComponent(jLabel58, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addContainerGap())
    );
    supplierDuesPanelLayout.setVerticalGroup(
        supplierDuesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(supplierDuesPanelLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabel54, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jLabel58)
            .addContainerGap(26, Short.MAX_VALUE))
        .addComponent(jLabel60, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );

    jPanel2.add(supplierDuesPanel);

    supplierDuesPanel3.setBackground(new java.awt.Color(255, 255, 255));
    supplierDuesPanel3.setOpaque(false);
    supplierDuesPanel3.setPreferredSize(new java.awt.Dimension(226, 100));

    CashReceivedLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
    CashReceivedLabel.setForeground(new java.awt.Color(0, 0, 102));
    CashReceivedLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    CashReceivedLabel.setText("Cash Received");

    cashReceivedValueLabel.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
    cashReceivedValueLabel.setForeground(new java.awt.Color(0, 0, 0));
    cashReceivedValueLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    cashReceivedValueLabel.setText("Rs.0");

    jLabel67.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabel67.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icon-cash-received-32.png"))); // NOI18N

    javax.swing.GroupLayout supplierDuesPanel3Layout = new javax.swing.GroupLayout(supplierDuesPanel3);
    supplierDuesPanel3.setLayout(supplierDuesPanel3Layout);
    supplierDuesPanel3Layout.setHorizontalGroup(
        supplierDuesPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, supplierDuesPanel3Layout.createSequentialGroup()
            .addGap(9, 9, 9)
            .addComponent(jLabel67, javax.swing.GroupLayout.PREFERRED_SIZE, 49, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(33, 33, 33)
            .addGroup(supplierDuesPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(cashReceivedValueLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 159, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(CashReceivedLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 172, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addContainerGap(34, Short.MAX_VALUE))
    );
    supplierDuesPanel3Layout.setVerticalGroup(
        supplierDuesPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(supplierDuesPanel3Layout.createSequentialGroup()
            .addContainerGap()
            .addGroup(supplierDuesPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jLabel67, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(supplierDuesPanel3Layout.createSequentialGroup()
                    .addComponent(CashReceivedLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                    .addComponent(cashReceivedValueLabel)
                    .addGap(0, 20, Short.MAX_VALUE)))
            .addContainerGap())
    );

    jPanel2.add(supplierDuesPanel3);

    javax.swing.GroupLayout MainPanelLayout = new javax.swing.GroupLayout(MainPanel);
    MainPanel.setLayout(MainPanelLayout);
    MainPanelLayout.setHorizontalGroup(
        MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(headingPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 1099, Short.MAX_VALUE)
        .addGroup(MainPanelLayout.createSequentialGroup()
            .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jPanel2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addComponent(Panel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(MainPanelLayout.createSequentialGroup()
                    .addGap(6, 6, 6)
                    .addGroup(MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(DataPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jScrollPane1))))
            .addContainerGap())
    );
    MainPanelLayout.setVerticalGroup(
        MainPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(MainPanelLayout.createSequentialGroup()
            .addComponent(headingPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 77, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(Panel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(18, 18, 18)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
            .addComponent(DataPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(18, 18, 18)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 262, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap(15, Short.MAX_VALUE))
    );

    getContentPane().add(MainPanel, java.awt.BorderLayout.CENTER);

    pack();
    }// </editor-fold>//GEN-END:initComponents

    private void fromDateTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_fromDateTextFieldActionPerformed
        generateReport();
    }//GEN-LAST:event_fromDateTextFieldActionPerformed

    private void generateButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_generateButtonActionPerformed
        generateReport();
    }//GEN-LAST:event_generateButtonActionPerformed

    private void clearButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearButtonActionPerformed
        clearReportForm();
    }//GEN-LAST:event_clearButtonActionPerformed

    private void btnPrintReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintReportActionPerformed
        printCurrentReport();
    }//GEN-LAST:event_btnPrintReportActionPerformed

    private void periodComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_periodComboBoxActionPerformed
       fromDateTextField.setText("");
       toDateTextField.setText("");
    }//GEN-LAST:event_periodComboBoxActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new ReportFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel CashReceivedLabel;
    private javax.swing.JPanel DataPanel;
    private javax.swing.JLabel Label61;
    private javax.swing.JPanel MainPanel;
    private javax.swing.JPanel Panel;
    private javax.swing.JTable Table;
    private javax.swing.JButton backButton;
    private javax.swing.JLabel badrLabel;
    private javax.swing.JButton btnPrintReport;
    private javax.swing.JLabel cashReceivedValueLabel;
    private javax.swing.JButton clearButton;
    private javax.swing.JLabel fromDateLabel;
    private javax.swing.JTextField fromDateTextField;
    private javax.swing.JButton generateButton;
    private javax.swing.JPanel headingPanel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel24;
    private javax.swing.JLabel jLabel25;
    private javax.swing.JLabel jLabel26;
    private javax.swing.JLabel jLabel27;
    private javax.swing.JLabel jLabel28;
    private javax.swing.JLabel jLabel29;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel30;
    private javax.swing.JLabel jLabel31;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JLabel jLabel33;
    private javax.swing.JLabel jLabel34;
    private javax.swing.JLabel jLabel35;
    private javax.swing.JLabel jLabel36;
    private javax.swing.JLabel jLabel37;
    private javax.swing.JLabel jLabel38;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel40;
    private javax.swing.JLabel jLabel41;
    private javax.swing.JLabel jLabel42;
    private javax.swing.JLabel jLabel43;
    private javax.swing.JLabel jLabel44;
    private javax.swing.JLabel jLabel45;
    private javax.swing.JLabel jLabel46;
    private javax.swing.JLabel jLabel47;
    private javax.swing.JLabel jLabel48;
    private javax.swing.JLabel jLabel49;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel50;
    private javax.swing.JLabel jLabel51;
    private javax.swing.JLabel jLabel52;
    private javax.swing.JLabel jLabel53;
    private javax.swing.JLabel jLabel54;
    private javax.swing.JLabel jLabel55;
    private javax.swing.JLabel jLabel56;
    private javax.swing.JLabel jLabel57;
    private javax.swing.JLabel jLabel58;
    private javax.swing.JLabel jLabel59;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel60;
    private javax.swing.JLabel jLabel62;
    private javax.swing.JLabel jLabel63;
    private javax.swing.JLabel jLabel67;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel12;
    private javax.swing.JPanel jPanel13;
    private javax.swing.JPanel jPanel14;
    private javax.swing.JPanel jPanel15;
    private javax.swing.JPanel jPanel16;
    private javax.swing.JPanel jPanel17;
    private javax.swing.JPanel jPanel18;
    private javax.swing.JPanel jPanel19;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel20;
    private javax.swing.JPanel jPanel21;
    private javax.swing.JPanel jPanel22;
    private javax.swing.JPanel jPanel23;
    private javax.swing.JPanel jPanel24;
    private javax.swing.JPanel jPanel25;
    private javax.swing.JPanel jPanel26;
    private javax.swing.JPanel jPanel27;
    private javax.swing.JPanel jPanel28;
    private javax.swing.JPanel jPanel29;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel30;
    private javax.swing.JPanel jPanel31;
    private javax.swing.JPanel jPanel32;
    private javax.swing.JPanel jPanel38;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JRadioButton jRadioButton1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JToolBar jToolBar1;
    private javax.swing.JPanel netProfitPanel;
    private javax.swing.JComboBox<String> periodComboBox;
    private javax.swing.JLabel periodLabel;
    private javax.swing.JComboBox<String> reportTypeComboBox;
    private javax.swing.JLabel reportTypeLabel;
    private javax.swing.JLabel reportsLabel;
    private javax.swing.JPanel supplierDuesPanel;
    private javax.swing.JPanel supplierDuesPanel1;
    private javax.swing.JPanel supplierDuesPanel3;
    private javax.swing.JLabel toDateLabel;
    private javax.swing.JTextField toDateTextField;
    private javax.swing.JPanel todayPurchasePanel;
    private javax.swing.JPanel todaySalesPanel;
    // End of variables declaration//GEN-END:variables
}
