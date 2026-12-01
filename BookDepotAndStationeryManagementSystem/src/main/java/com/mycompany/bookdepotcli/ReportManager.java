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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
public class ReportManager {
    // =========================================================================
    // CUSTOM MERGE SORT (O(n log n) - Sorts by Date DESC, then Invoice No. DESC)
    // =========================================================================
    private void mergeSortReportRows(String[][] rows, int left, int right) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortReportRows(rows, left, mid);
        mergeSortReportRows(rows, mid + 1, right);
        merge(rows, left, mid, right);
    }

    private void merge(String[][] rows, int left, int mid, int right) {
        int n1 = mid - left + 1;
        int n2 = right - mid;
        String[][] leftArray = new String[n1][];
        String[][] rightArray = new String[n2][];
        for (int i = 0; i < n1; i++) {
            leftArray[i] = rows[left + i];
        }
        for (int j = 0; j < n2; j++) {
            rightArray[j] = rows[mid + 1 + j];
        }
        int i = 0, j = 0, k = left;
        while (i < n1 && j < n2) {
            String dateLeft = leftArray[i][0] == null ? "" : leftArray[i][0];
            String dateRight = rightArray[j][0] == null ? "" : rightArray[j][0];
            int dateCmp = dateLeft.compareTo(dateRight);
            if (dateCmp > 0) {
                // Latest date first
                rows[k++] = leftArray[i++];
            } else if (dateCmp < 0) {
                rows[k++] = rightArray[j++];
            } else {
                // Same date: sort by Invoice No. descending (e.g., S-5 before S-4)
                int invLeft = extractInvoiceNumber(leftArray[i][1]);
                int invRight = extractInvoiceNumber(rightArray[j][1]);

                if (invLeft >= invRight) {
                    rows[k++] = leftArray[i++];
                } else {
                    rows[k++] = rightArray[j++];
                }
            }
        }
        while (i < n1) {
            rows[k++] = leftArray[i++];
        }
        while (j < n2) {
            rows[k++] = rightArray[j++];
        }
    }
    private int extractInvoiceNumber(String invoiceStr) {
        if (invoiceStr == null) {
            return 0;
        }
        String digits = invoiceStr.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    // =========================================================================
    // REPORT GENERATION & SUMMARY METHODS
    // =========================================================================
    public BigDecimal[] getTodaySummary() throws SQLException {
        BigDecimal todaySales = BigDecimal.ZERO;
        BigDecimal todayPurchases = BigDecimal.ZERO;
        BigDecimal todayCogs = BigDecimal.ZERO;
        BigDecimal supplierDues = BigDecimal.ZERO;
        BigDecimal customerDues = BigDecimal.ZERO;
        BigDecimal cashReceived = BigDecimal.ZERO;
        String salesSql ="SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM sales "
                + "WHERE date(sale_date, 'localtime') = date('now', 'localtime')";
        String cogsSql = "SELECT COALESCE(SUM(si.quantity * CAST(si.unit_cost_at_sale AS REAL)), 0) "
                + "FROM sale_items si "
                + "JOIN sales s ON si.sale_id = s.sale_id "
                + "WHERE date(s.sale_date, 'localtime') = date('now', 'localtime')";
        String purchasesSql ="SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM purchases "
                + "WHERE date(purchase_date, 'localtime') = date('now', 'localtime')";
        String duesSql ="SELECT COALESCE(SUM(CAST(balance_due AS REAL)), 0) "
                + "FROM purchases";
        String customerDuesSql = "SELECT COALESCE(SUM(CAST(balance_due AS REAL)), 0) "
                + "FROM sales";
        String cashReceivedSql = "SELECT COALESCE(SUM(CAST(amount AS REAL)), 0) FROM payments "
                + "WHERE party_type = 'CUSTOMER' "
                + "AND date(payment_date, 'localtime') = date('now', 'localtime')";
        try (Connection connection = DatabaseManager.getConnection()) {
            todaySales = querySingleAmount(connection, salesSql);
            todayCogs = querySingleAmount(connection, cogsSql);
            todayPurchases = querySingleAmount(connection, purchasesSql);
            supplierDues = querySingleAmount(connection, duesSql);
            customerDues = querySingleAmount(connection, customerDuesSql);
            cashReceived = querySingleAmount(connection, cashReceivedSql);
        }
        BigDecimal netProfit = todaySales.subtract(todayCogs);
        return new BigDecimal[]{todaySales, todayPurchases, netProfit, supplierDues, customerDues, cashReceived};
    }
    
    private BigDecimal querySingleAmount(Connection connection, String sql) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next() && rs.getString(1) != null) {
                return new BigDecimal(rs.getString(1));
            }
            return BigDecimal.ZERO;
        }
    }

    public String[][] getReportRows(String reportType,String fromDate,String toDate) 
            throws SQLException {
        validateDateRange(fromDate, toDate);
        String type = reportType == null ? "Sales Report" : reportType.trim();
        String[][] rows;
        if ("Purchase Report".equalsIgnoreCase(type)) {
            rows = fetchPurchaseReportRows(fromDate, toDate);
        } else if ("Supplier Dues".equalsIgnoreCase(type)) {
            rows = fetchSupplierDuesRows(fromDate, toDate);
        } else if ("Customer Dues".equalsIgnoreCase(type)) {
            rows = fetchCustomerDuesRows(fromDate, toDate);
        } else if ("Payment History".equalsIgnoreCase(type)) {
            rows = fetchPaymentHistoryRows(fromDate, toDate);            
        } else if ("Low Stock Report".equalsIgnoreCase(type) || "Low Stock Alert".equalsIgnoreCase(type)) {
            rows = fetchLowStockReportRows();
        } else {
            rows = fetchSalesReportRows(fromDate, toDate);
        }
        if (!("Low Stock Report".equalsIgnoreCase(type) || "Low Stock Alert".equalsIgnoreCase(type))) {
            for (int i = 0; i < rows.length; i++) {
                rows[i][3] = formatMoney(rows[i][3]);
                rows[i][5] = formatMoney(rows[i][5]);
            }
        }
        // Apply Custom Merge Sort on rows (Latest Date & Invoice No. First)
        if (rows.length > 1) {
            mergeSortReportRows(rows, 0, rows.length - 1);
        }
        return rows;
    }

    private void validateDateRange(String fromDate, String toDate) throws SQLException {
        boolean hasFrom = fromDate != null && !fromDate.trim().isEmpty();
        boolean hasTo = toDate != null && !toDate.trim().isEmpty();
        if (!hasFrom && !hasTo) {
            return;
        }
        if (hasFrom != hasTo) {
            throw new SQLException("Please enter both From Date and To Date (YYYY-MM-DD).");
        }
        try {
            LocalDate from = LocalDate.parse(fromDate.trim());
            LocalDate to = LocalDate.parse(toDate.trim());
            if (from.isAfter(to)) {
                throw new SQLException("From Date cannot be after To Date.");
            }
        } catch (DateTimeParseException e) {
            throw new SQLException("Invalid date format. Use YYYY-MM-DD (e.g. 2026-11-22).");
        }
    }

    private String[][] fetchSalesReportRows(String fromDate, String toDate) throws SQLException {
        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate ? "WHERE date(s.sale_date, 'localtime') BETWEEN ? AND ? " : "";
        String countSql = "SELECT COUNT(*) FROM sales s " + whereClause;
        String sql ="SELECT date(s.sale_date, 'localtime') AS dt, "
                + "'S-' || s.sale_id AS inv, "
                + "CASE WHEN s.customer_name <> '' "
                + "THEN s.customer_name || ' (' || s.customer_phone || ') - ' || COUNT(si.sale_item_id) || ' item(s)' "
                + "ELSE 'Walk-in - ' || COUNT(si.sale_item_id) || ' item(s)' END AS party, "
                + "s.total_amount AS amt, "
                + "s.payment_status AS status, "
                + "s.balance_due AS bal "
                + "FROM sales s "
                + "LEFT JOIN sale_items si ON s.sale_id = si.sale_id "
                + whereClause
                + "GROUP BY s.sale_id";
        try (Connection connection = DatabaseManager.getConnection()) {
            int count = getCount(connection, countSql, filterByDate, fromDate, toDate);
            String[][] rows = new String[count][6];
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                if (filterByDate) {
                    stmt.setString(1, fromDate.trim());
                    stmt.setString(2, toDate.trim());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int idx = 0;
                    while (rs.next() && idx < count) {
                        rows[idx][0] = rs.getString("dt");
                        rows[idx][1] = rs.getString("inv");
                        rows[idx][2] = rs.getString("party");
                        rows[idx][3] = rs.getString("amt");
                        rows[idx][4] = rs.getString("status");
                        rows[idx][5] = rs.getString("bal");
                        idx++;
                    }
                }
            }
            return rows;
        }
    }

    private String[][] fetchPurchaseReportRows(String fromDate, String toDate) throws SQLException {
        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate? "WHERE date(p.purchase_date, 'localtime') BETWEEN ? AND ? " : "";
        String countSql = "SELECT COUNT(*) FROM purchases p " + whereClause;
        String sql ="SELECT date(p.purchase_date, 'localtime') AS dt, "
                + "COALESCE(NULLIF(p.invoice_number, ''), 'P-' || p.purchase_id) AS inv, "
                + "COALESCE(NULLIF(p.supplier_name, ''), 'Supplier') AS party, "
                + "p.total_amount AS amt, "
                + "p.payment_status AS status, "
                + "p.balance_due AS bal "
                + "FROM purchases p "
                + whereClause;
        try (Connection connection = DatabaseManager.getConnection()) {
            int count = getCount(connection, countSql, filterByDate, fromDate, toDate);
            String[][] rows = new String[count][6];
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                if (filterByDate) {
                    stmt.setString(1, fromDate.trim());
                    stmt.setString(2, toDate.trim());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int idx = 0;
                    while (rs.next() && idx < count) {
                        rows[idx][0] = rs.getString("dt");
                        rows[idx][1] = rs.getString("inv");
                        rows[idx][2] = rs.getString("party");
                        rows[idx][3] = rs.getString("amt");
                        rows[idx][4] = rs.getString("status");
                        rows[idx][5] = rs.getString("bal");
                        idx++;
                    }
                }
            }
            return rows;
        }
    }

    private String[][] fetchSupplierDuesRows(String fromDate, String toDate) throws SQLException {
        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate
                ? "WHERE CAST(p.balance_due AS REAL) > 0 AND date(p.purchase_date, 'localtime') BETWEEN ? AND ? "
                : "WHERE CAST(p.balance_due AS REAL) > 0 ";

        String countSql = "SELECT COUNT(*) FROM purchases p " + whereClause;
        String sql =
                "SELECT date(p.purchase_date, 'localtime') AS dt, "
                + "COALESCE(NULLIF(p.invoice_number, ''), 'P-' || p.purchase_id) AS inv, "
                + "COALESCE(NULLIF(p.supplier_name, ''), 'Supplier') AS party, "
                + "p.total_amount AS amt, "
                + "p.payment_status AS status, "
                + "p.balance_due AS bal "
                + "FROM purchases p "
                + whereClause;

        try (Connection connection = DatabaseManager.getConnection()) {
            int count = getCount(connection, countSql, filterByDate, fromDate, toDate);
            String[][] rows = new String[count][6];
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                if (filterByDate) {
                    stmt.setString(1, fromDate.trim());
                    stmt.setString(2, toDate.trim());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int idx = 0;
                    while (rs.next() && idx < count) {
                        rows[idx][0] = rs.getString("dt");
                        rows[idx][1] = rs.getString("inv");
                        rows[idx][2] = rs.getString("party");
                        rows[idx][3] = rs.getString("amt");
                        rows[idx][4] = rs.getString("status");
                        rows[idx][5] = rs.getString("bal");
                        idx++;
                    }
                }
            }
            return rows;
        }
    }
    
    private String[][] fetchCustomerDuesRows(String fromDate, String toDate) throws SQLException {
        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate
                ? "WHERE CAST(s.balance_due AS REAL) > 0 AND date(s.sale_date, 'localtime') BETWEEN ? AND ? "
                : "WHERE CAST(s.balance_due AS REAL) > 0 ";
        String countSql = "SELECT COUNT(*) FROM sales s " + whereClause;
        String sql = "SELECT date(s.sale_date, 'localtime') AS dt, "
                + "'S-' || s.sale_id AS inv, "
                + "s.customer_name || ' (' || s.customer_phone || ')' AS party, "
                + "s.total_amount AS amt, "
                + "s.payment_status AS status, "
                + "s.balance_due AS bal "
                + "FROM sales s "
                + whereClause;
        try (Connection connection = DatabaseManager.getConnection()) {
            int count = getCount(connection, countSql, filterByDate, fromDate, toDate);
            String[][] rows = new String[count][6];
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                if (filterByDate) {
                    stmt.setString(1, fromDate.trim());
                    stmt.setString(2, toDate.trim());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int idx = 0;
                    while (rs.next() && idx < count) {
                        rows[idx][0] = rs.getString("dt");
                        rows[idx][1] = rs.getString("inv");
                        rows[idx][2] = rs.getString("party");
                        rows[idx][3] = rs.getString("amt");
                        rows[idx][4] = rs.getString("status");
                        rows[idx][5] = rs.getString("bal");
                        idx++;
                    }
                }
            }
            return rows;
        }
    }
    private String[][] fetchLowStockReportRows() throws SQLException {
        Product[] lowStock = new DashboardManager().getLowStockProducts();
        String[][] rows = new String[lowStock.length][6];
        String today = LocalDate.now().toString();
        for (int i = 0; i < lowStock.length; i++) {
            Product p = lowStock[i];
            BigDecimal stockValue = p.getAverageCost().multiply(BigDecimal.valueOf(p.getQuantity()));
            rows[i][0] = today;
            rows[i][1] = p.getProductId();
            rows[i][2] = p.getName() + " (Stock: " + p.getQuantity() + "/" + p.getReorderLevel() + ")";
            rows[i][3] = stockValue.toPlainString();
            rows[i][4] = p.getQuantity() == 0 ? "Out of Stock" : "Low Stock";
            rows[i][5] = "Reorder Needed";
        }
        return rows;
    }

    private int getCount(Connection connection,String countSql,boolean filterByDate,String fromDate,String toDate) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(countSql)) {
            if (filterByDate) {
                stmt.setString(1, fromDate.trim());
                stmt.setString(2, toDate.trim());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
        
    private String formatMoney(String value) {
        try {
            return new BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        } catch (RuntimeException e) {
            return value;
        }
    }
        
    private String[][] fetchPaymentHistoryRows(String fromDate, String toDate) throws SQLException {
        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate
                ? "WHERE date(payment_date, 'localtime') BETWEEN ? AND ? " : "";
        String countSql = "SELECT COUNT(*) FROM payments " + whereClause;
        String sql = "SELECT date(payment_date, 'localtime') AS dt, invoice AS inv, "
                + "CASE WHEN party_name = '' THEN 'Walk-in' ELSE party_name END AS party, "
                + "amount AS amt, "
                + "CASE party_type WHEN 'CUSTOMER' THEN 'RECEIVED' ELSE 'PAID' END AS status, "
                + "balance_after AS bal "
                + "FROM payments " + whereClause;
        try (Connection connection = DatabaseManager.getConnection()) {
            int count = getCount(connection, countSql, filterByDate, fromDate, toDate);
            String[][] rows = new String[count][6];
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                if (filterByDate) {
                    stmt.setString(1, fromDate.trim());
                    stmt.setString(2, toDate.trim());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    int idx = 0;
                    while (rs.next() && idx < count) {
                        rows[idx][0] = rs.getString("dt");
                        rows[idx][1] = rs.getString("inv");
                        rows[idx][2] = rs.getString("party");
                        rows[idx][3] = rs.getString("amt");
                        rows[idx][4] = rs.getString("status");
                        rows[idx][5] = rs.getString("bal");
                        idx++;
                    }
                }
            }
            return rows;
        }
    }
}