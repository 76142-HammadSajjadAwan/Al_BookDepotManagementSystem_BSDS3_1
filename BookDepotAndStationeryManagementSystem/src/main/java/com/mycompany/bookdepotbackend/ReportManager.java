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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ReportManager {
    private static final DateTimeFormatter DB_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");

    // =========================================================================
    // MANUAL SINGLY LINKED LIST FOR UNIQUE CUSTOMER / SUPPLIER NAMES
    // =========================================================================
    private static class UniqueNameNode {
        final String name;
        UniqueNameNode next;

        UniqueNameNode(String name) {
            this.name = name;
        }
    }

    private static class UniqueNameList {
        private UniqueNameNode head;
        private UniqueNameNode tail;
        private int count;

        void addUnique(String name) {
            if (name == null || name.trim().isEmpty()) {
                return;
            }
            String clean = name.trim();
            UniqueNameNode current = head;
            while (current != null) {
                if (current.name.equalsIgnoreCase(clean)) {
                    return;
                }
                current = current.next;
            }
            UniqueNameNode node = new UniqueNameNode(clean);
            if (head == null) {
                head = node;
                tail = node;
            } else {
                tail.next = node;
                tail = node;
            }
            count++;
        }

        String[] toArray() {
            String[] result = new String[count];
            UniqueNameNode current = head;
            int i = 0;
            while (current != null) {
                result[i++] = current.name;
                current = current.next;
            }
            return result;
        }
    }

    // =========================================================================
    // CUSTOM MERGE SORT (O(n log n) - Sorts Report Rows by Date DESC, Invoice DESC)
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
                rows[k++] = leftArray[i++];
            } else if (dateCmp < 0) {
                rows[k++] = rightArray[j++];
            } else {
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
    // CUSTOMER COMPLETE LIFETIME LEDGER (BY NAME, DATE & TIME)
    // =========================================================================
    public String[] findMatchingCustomers(String nameQuery) throws SQLException {
        if (nameQuery == null || nameQuery.trim().isEmpty()) {
            return new String[0];
        }
        String pattern = "%" + nameQuery.trim() + "%";
        UniqueNameList names = new UniqueNameList();

        String salesCustomersSql =
                "SELECT DISTINCT TRIM(customer_name) AS cname "
                + "FROM sales "
                + "WHERE TRIM(customer_name) <> '' "
                + "AND LOWER(TRIM(customer_name)) LIKE LOWER(?) "
                + "ORDER BY cname ASC";

        String paymentCustomersSql =
                "SELECT DISTINCT TRIM(party_name) AS cname "
                + "FROM payments "
                + "WHERE party_type = 'CUSTOMER' "
                + "AND TRIM(party_name) <> '' "
                + "AND LOWER(TRIM(party_name)) LIKE LOWER(?) "
                + "ORDER BY cname ASC";

        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement stmt = connection.prepareStatement(salesCustomersSql)) {
                stmt.setString(1, pattern);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        names.addUnique(rs.getString("cname"));
                    }
                }
            }
            try (PreparedStatement stmt = connection.prepareStatement(paymentCustomersSql)) {
                stmt.setString(1, pattern);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        names.addUnique(rs.getString("cname"));
                    }
                }
            }
        }
        return names.toArray();
    }

    public String[][] getCustomerLedgerRows(String customerName, boolean exactMatch) throws SQLException {
        if (customerName == null || customerName.trim().isEmpty()) {
            throw new SQLException("Please enter a customer name to search.");
        }
        String cleanQuery = customerName.trim();
        String matchValue = exactMatch ? cleanQuery : ("%" + cleanQuery + "%");
        String condition = exactMatch
                ? "LOWER(TRIM(%s)) = LOWER(?)"
                : "LOWER(TRIM(%s)) LIKE LOWER(?)";

        String salesSql =
                "SELECT s.sale_id, "
                + "datetime(s.sale_date, 'localtime') AS dt, "
                + "TRIM(s.customer_name) AS cname, "
                + "TRIM(COALESCE(s.customer_phone, '')) AS cphone, "
                + "s.total_amount, "
                + "s.amount_paid, "
                + "s.balance_due, "
                + "s.payment_status, "
                + "COALESCE(GROUP_CONCAT(si.product_name || ' x' || si.quantity || ' (Rs.' || si.line_total || ')', ', '), 'No items') AS items_summary "
                + "FROM sales s "
                + "LEFT JOIN sale_items si ON s.sale_id = si.sale_id "
                + "WHERE TRIM(s.customer_name) <> '' AND " + String.format(condition, "s.customer_name") + " "
                + "GROUP BY s.sale_id "
                + "ORDER BY datetime(s.sale_date, 'localtime') ASC, s.sale_id ASC";

        String paymentsSql =
                "SELECT p.payment_id, "
                + "datetime(p.payment_date, 'localtime') AS dt, "
                + "p.invoice, "
                + "TRIM(p.party_name) AS cname, "
                + "p.amount, "
                + "p.balance_after "
                + "FROM payments p "
                + "LEFT JOIN sales s ON p.invoice = ('S-' || s.sale_id) "
                + "WHERE p.party_type = 'CUSTOMER' "
                + "AND TRIM(p.party_name) <> '' "
                + "AND " + String.format(condition, "p.party_name") + " "
                + "AND (s.sale_id IS NULL OR ABS(strftime('%s', p.payment_date) - strftime('%s', s.sale_date)) > 5) "
                + "ORDER BY datetime(p.payment_date, 'localtime') ASC, p.payment_id ASC";

        LedgerNode head = null;
        LedgerNode tail = null;
        int entryCount = 0;

        BigDecimal totalShopping = BigDecimal.ZERO;
        BigDecimal totalRemainingDue = BigDecimal.ZERO;
        int saleCount = 0;

        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement stmt = connection.prepareStatement(salesSql)) {
                stmt.setString(1, matchValue);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String rawDt = rs.getString("dt");
                        int saleId = rs.getInt("sale_id");
                        String cname = rs.getString("cname");
                        String cphone = rs.getString("cphone");
                        BigDecimal billAmt = parseMoney(rs.getString("total_amount"));
                        BigDecimal paidAtSale = parseMoney(rs.getString("amount_paid"));
                        BigDecimal balDue = parseMoney(rs.getString("balance_due"));
                        String status = rs.getString("payment_status");
                        String items = rs.getString("items_summary");

                        totalShopping = totalShopping.add(billAmt);
                        totalRemainingDue = totalRemainingDue.add(balDue);
                        saleCount++;

                        String partyHeader = cphone.isEmpty() ? cname : (cname + " (" + cphone + ")");
                        String details = partyHeader
                                + " | Items: " + items
                                + " | Paid at sale: Rs. " + formatDecimal(paidAtSale);

                        LedgerNode node = new LedgerNode(new LedgerEntry(
                                rawDt,
                                1,
                                saleId,
                                formatDateTime(rawDt),
                                "S-" + saleId,
                                details,
                                formatDecimal(billAmt),
                                "SALE (" + (status == null ? "PAID" : status) + ")",
                                formatDecimal(balDue)
                        ));
                        if (head == null) {
                            head = node;
                            tail = node;
                        } else {
                            tail.next = node;
                            tail = node;
                        }
                        entryCount++;
                    }
                }
            }

            try (PreparedStatement stmt = connection.prepareStatement(paymentsSql)) {
                stmt.setString(1, matchValue);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String rawDt = rs.getString("dt");
                        int payId = rs.getInt("payment_id");
                        String invoice = rs.getString("invoice");
                        String cname = rs.getString("cname");
                        BigDecimal paidAmt = parseMoney(rs.getString("amount"));
                        BigDecimal balAfter = parseMoney(rs.getString("balance_after"));

                        String details = cname + " | Cash Payment Received against " + invoice;
                        LedgerNode node = new LedgerNode(new LedgerEntry(
                                rawDt,
                                2,
                                payId,
                                formatDateTime(rawDt),
                                "PAY-" + payId + " (" + invoice + ")",
                                details,
                                formatDecimal(paidAmt),
                                "PAYMENT RECEIVED",
                                formatDecimal(balAfter)
                        ));
                        if (head == null) {
                            head = node;
                            tail = node;
                        } else {
                            tail.next = node;
                            tail = node;
                        }
                        entryCount++;
                    }
                }
            }
        }

        if (entryCount == 0) {
            return new String[0][6];
        }

        LedgerEntry[] sortedEntries = new LedgerEntry[entryCount];
        LedgerNode curr = head;
        int idx = 0;
        while (curr != null) {
            sortedEntries[idx++] = curr.data;
            curr = curr.next;
        }
        if (entryCount > 1) {
            mergeSortLedgerEntries(sortedEntries, 0, entryCount - 1);
        }

        BigDecimal totalPaidOverall = totalShopping.subtract(totalRemainingDue);
        if (totalPaidOverall.compareTo(BigDecimal.ZERO) < 0) {
            totalPaidOverall = BigDecimal.ZERO;
        }

        String[][] rows = new String[entryCount + 1][6];
        for (int i = 0; i < entryCount; i++) {
            LedgerEntry e = sortedEntries[i];
            rows[i][0] = e.displayDateTime;
            rows[i][1] = e.reference;
            rows[i][2] = e.details;
            rows[i][3] = e.amount;
            rows[i][4] = e.status;
            rows[i][5] = e.balance;
        }

        int lastIdx = entryCount;
        rows[lastIdx][0] = "ALL-TIME TOTAL";
        rows[lastIdx][1] = saleCount + " Bill(s)";
        rows[lastIdx][2] = "Customer: " + cleanQuery
                + " | Total Shopping: Rs. " + formatDecimal(totalShopping)
                + " | Total Paid: Rs. " + formatDecimal(totalPaidOverall);
        rows[lastIdx][3] = formatDecimal(totalShopping);
        rows[lastIdx][4] = totalRemainingDue.compareTo(BigDecimal.ZERO) > 0 ? "CUSTOMER DUE" : "CLEAR";
        rows[lastIdx][5] = formatDecimal(totalRemainingDue);

        return rows;
    }

    // =========================================================================
    // SUPPLIER COMPLETE LIFETIME LEDGER (BY NAME, DATE & TIME)
    // =========================================================================
    public String[] findMatchingSuppliers(String nameQuery) throws SQLException {
        if (nameQuery == null || nameQuery.trim().isEmpty()) {
            return new String[0];
        }
        String pattern = "%" + nameQuery.trim() + "%";
        UniqueNameList names = new UniqueNameList();

        String suppliersTableSql =
                "SELECT DISTINCT TRIM(supplier_name) AS sname "
                + "FROM suppliers "
                + "WHERE TRIM(supplier_name) <> '' "
                + "AND LOWER(TRIM(supplier_name)) LIKE LOWER(?) "
                + "ORDER BY sname ASC";

        String purchasesSupplierSql =
                "SELECT DISTINCT TRIM(supplier_name) AS sname "
                + "FROM purchases "
                + "WHERE TRIM(supplier_name) <> '' "
                + "AND LOWER(TRIM(supplier_name)) LIKE LOWER(?) "
                + "ORDER BY sname ASC";

        String paymentsSupplierSql =
                "SELECT DISTINCT TRIM(party_name) AS sname "
                + "FROM payments "
                + "WHERE party_type = 'SUPPLIER' "
                + "AND TRIM(party_name) <> '' "
                + "AND LOWER(TRIM(party_name)) LIKE LOWER(?) "
                + "ORDER BY sname ASC";

        try (Connection connection = DatabaseManager.getConnection()) {
            for (String sql : new String[]{suppliersTableSql, purchasesSupplierSql, paymentsSupplierSql}) {
                try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                    stmt.setString(1, pattern);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            names.addUnique(rs.getString("sname"));
                        }
                    }
                }
            }
        }
        return names.toArray();
    }

    public String[][] getSupplierLedgerRows(String supplierName, boolean exactMatch) throws SQLException {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new SQLException("Please enter a supplier name to search.");
        }
        String cleanQuery = supplierName.trim();
        String matchValue = exactMatch ? cleanQuery : ("%" + cleanQuery + "%");
        String condition = exactMatch
                ? "LOWER(TRIM(%s)) = LOWER(?)"
                : "LOWER(TRIM(%s)) LIKE LOWER(?)";

        String purchasesSql =
                "SELECT p.purchase_id, "
                + "datetime(p.purchase_date, 'localtime') AS dt, "
                + "COALESCE(NULLIF(TRIM(p.invoice_number), ''), 'P-' || p.purchase_id) AS inv, "
                + "TRIM(p.supplier_name) AS sname, "
                + "p.total_amount, "
                + "p.amount_paid, "
                + "p.balance_due, "
                + "p.payment_status, "
                + "COALESCE(GROUP_CONCAT(pi.product_name || ' x' || pi.quantity || ' (Rs.' || pi.line_total || ')', ', '), 'No items') AS items_summary "
                + "FROM purchases p "
                + "LEFT JOIN purchase_items pi ON p.purchase_id = pi.purchase_id "
                + "WHERE TRIM(p.supplier_name) <> '' AND " + String.format(condition, "p.supplier_name") + " "
                + "GROUP BY p.purchase_id "
                + "ORDER BY datetime(p.purchase_date, 'localtime') ASC, p.purchase_id ASC";

        String paymentsSql =
                "SELECT py.payment_id, "
                + "datetime(py.payment_date, 'localtime') AS dt, "
                + "py.invoice, "
                + "TRIM(py.party_name) AS sname, "
                + "py.amount, "
                + "py.balance_after "
                + "FROM payments py "
                + "LEFT JOIN purchases p ON (COALESCE(NULLIF(TRIM(p.invoice_number), ''), 'P-' || p.purchase_id) = py.invoice) "
                + "AND LOWER(TRIM(p.supplier_name)) = LOWER(TRIM(py.party_name)) "
                + "WHERE py.party_type = 'SUPPLIER' "
                + "AND TRIM(py.party_name) <> '' "
                + "AND " + String.format(condition, "py.party_name") + " "
                + "AND (p.purchase_id IS NULL OR ABS(strftime('%s', py.payment_date) - strftime('%s', p.purchase_date)) > 5) "
                + "ORDER BY datetime(py.payment_date, 'localtime') ASC, py.payment_id ASC";

        LedgerNode head = null;
        LedgerNode tail = null;
        int entryCount = 0;

        BigDecimal totalPurchases = BigDecimal.ZERO;
        BigDecimal totalRemainingDue = BigDecimal.ZERO;
        int purchaseCount = 0;

        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement stmt = connection.prepareStatement(purchasesSql)) {
                stmt.setString(1, matchValue);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String rawDt = rs.getString("dt");
                        int purchaseId = rs.getInt("purchase_id");
                        String inv = rs.getString("inv");
                        String sname = rs.getString("sname");
                        BigDecimal billAmt = parseMoney(rs.getString("total_amount"));
                        BigDecimal paidAtPurchase = parseMoney(rs.getString("amount_paid"));
                        BigDecimal balDue = parseMoney(rs.getString("balance_due"));
                        String status = rs.getString("payment_status");
                        String items = rs.getString("items_summary");

                        totalPurchases = totalPurchases.add(billAmt);
                        totalRemainingDue = totalRemainingDue.add(balDue);
                        purchaseCount++;

                        String details = sname
                                + " | Items: " + items
                                + " | Paid at purchase: Rs. " + formatDecimal(paidAtPurchase);

                        LedgerNode node = new LedgerNode(new LedgerEntry(
                                rawDt,
                                1,
                                purchaseId,
                                formatDateTime(rawDt),
                                inv,
                                details,
                                formatDecimal(billAmt),
                                "PURCHASE (" + (status == null ? "PAID" : status) + ")",
                                formatDecimal(balDue)
                        ));
                        if (head == null) {
                            head = node;
                            tail = node;
                        } else {
                            tail.next = node;
                            tail = node;
                        }
                        entryCount++;
                    }
                }
            }

            try (PreparedStatement stmt = connection.prepareStatement(paymentsSql)) {
                stmt.setString(1, matchValue);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String rawDt = rs.getString("dt");
                        int payId = rs.getInt("payment_id");
                        String invoice = rs.getString("invoice");
                        String sname = rs.getString("sname");
                        BigDecimal paidAmt = parseMoney(rs.getString("amount"));
                        BigDecimal balAfter = parseMoney(rs.getString("balance_after"));

                        String details = sname + " | Payment Paid against " + invoice;
                        LedgerNode node = new LedgerNode(new LedgerEntry(
                                rawDt,
                                2,
                                payId,
                                formatDateTime(rawDt),
                                "PAY-" + payId + " (" + invoice + ")",
                                details,
                                formatDecimal(paidAmt),
                                "PAYMENT PAID",
                                formatDecimal(balAfter)
                        ));
                        if (head == null) {
                            head = node;
                            tail = node;
                        } else {
                            tail.next = node;
                            tail = node;
                        }
                        entryCount++;
                    }
                }
            }
        }

        if (entryCount == 0) {
            return new String[0][6];
        }

        LedgerEntry[] sortedEntries = new LedgerEntry[entryCount];
        LedgerNode curr = head;
        int idx = 0;
        while (curr != null) {
            sortedEntries[idx++] = curr.data;
            curr = curr.next;
        }
        if (entryCount > 1) {
            mergeSortLedgerEntries(sortedEntries, 0, entryCount - 1);
        }

        BigDecimal totalPaidOverall = totalPurchases.subtract(totalRemainingDue);
        if (totalPaidOverall.compareTo(BigDecimal.ZERO) < 0) {
            totalPaidOverall = BigDecimal.ZERO;
        }

        String[][] rows = new String[entryCount + 1][6];
        for (int i = 0; i < entryCount; i++) {
            LedgerEntry e = sortedEntries[i];
            rows[i][0] = e.displayDateTime;
            rows[i][1] = e.reference;
            rows[i][2] = e.details;
            rows[i][3] = e.amount;
            rows[i][4] = e.status;
            rows[i][5] = e.balance;
        }

        int lastIdx = entryCount;
        rows[lastIdx][0] = "ALL-TIME TOTAL";
        rows[lastIdx][1] = purchaseCount + " Bill(s)";
        rows[lastIdx][2] = "Supplier: " + cleanQuery
                + " | Total Purchases: Rs. " + formatDecimal(totalPurchases)
                + " | Total Paid: Rs. " + formatDecimal(totalPaidOverall);
        rows[lastIdx][3] = formatDecimal(totalPurchases);
        rows[lastIdx][4] = totalRemainingDue.compareTo(BigDecimal.ZERO) > 0 ? "SUPPLIER DUE" : "CLEAR";
        rows[lastIdx][5] = formatDecimal(totalRemainingDue);

        return rows;
    }

    private static class LedgerEntry {
        final String rawSortTime;
        final int eventOrder;
        final int recordId;
        final String displayDateTime;
        final String reference;
        final String details;
        final String amount;
        final String status;
        final String balance;

        LedgerEntry(String rawSortTime, int eventOrder, int recordId, String displayDateTime,
                    String reference, String details, String amount, String status, String balance) {
            this.rawSortTime = rawSortTime;
            this.eventOrder = eventOrder;
            this.recordId = recordId;
            this.displayDateTime = displayDateTime;
            this.reference = reference;
            this.details = details;
            this.amount = amount;
            this.status = status;
            this.balance = balance;
        }
    }

    private static class LedgerNode {
        final LedgerEntry data;
        LedgerNode next;

        LedgerNode(LedgerEntry data) {
            this.data = data;
        }
    }

    private void mergeSortLedgerEntries(LedgerEntry[] arr, int left, int right) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortLedgerEntries(arr, left, mid);
        mergeSortLedgerEntries(arr, mid + 1, right);
        mergeLedger(arr, left, mid, right);
    }

    private void mergeLedger(LedgerEntry[] arr, int left, int mid, int right) {
        int n1 = mid - left + 1;
        int n2 = right - mid;
        LedgerEntry[] leftArr = new LedgerEntry[n1];
        LedgerEntry[] rightArr = new LedgerEntry[n2];
        for (int i = 0; i < n1; i++) {
            leftArr[i] = arr[left + i];
        }
        for (int j = 0; j < n2; j++) {
            rightArr[j] = arr[mid + 1 + j];
        }
        int i = 0, j = 0, k = left;
        while (i < n1 && j < n2) {
            if (compareLedgerEntries(leftArr[i], rightArr[j]) <= 0) {
                arr[k++] = leftArr[i++];
            } else {
                arr[k++] = rightArr[j++];
            }
        }
        while (i < n1) {
            arr[k++] = leftArr[i++];
        }
        while (j < n2) {
            arr[k++] = rightArr[j++];
        }
    }

    private int compareLedgerEntries(LedgerEntry a, LedgerEntry b) {
        String timeA = a.rawSortTime == null ? "" : a.rawSortTime;
        String timeB = b.rawSortTime == null ? "" : b.rawSortTime;
        int timeCmp = timeA.compareTo(timeB);
        if (timeCmp != 0) {
            return timeCmp;
        }
        if (a.eventOrder != b.eventOrder) {
            return a.eventOrder < b.eventOrder ? -1 : 1;
        }
        return Integer.compare(a.recordId, b.recordId);
    }

    private String formatDateTime(String dbDateTime) {
        if (dbDateTime == null || dbDateTime.trim().isEmpty()) {
            return "";
        }
        try {
            LocalDateTime dt = LocalDateTime.parse(dbDateTime.trim(), DB_DATE_TIME);
            return dt.format(DISPLAY_DATE_TIME);
        } catch (DateTimeParseException e) {
            return dbDateTime;
        }
    }

    private BigDecimal parseMoney(String value) {
        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private String formatDecimal(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    // =========================================================================
    // TOP 5, AVERAGE & MINIMUM SELLING PRODUCTS REPORT (MANUAL LINKED LIST + MERGE SORT)
    // =========================================================================
    private static class ProductSalesStat {
        final String productId;
        final String productName;
        final int currentStock;
        int qtySold;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal netProfit = BigDecimal.ZERO;

        ProductSalesStat(String productId, String productName, int currentStock) {
            this.productId = productId;
            this.productName = productName;
            this.currentStock = currentStock;
        }
    }

    private static class ProductStatNode {
        final ProductSalesStat data;
        ProductStatNode next;

        ProductStatNode(ProductSalesStat data) {
            this.data = data;
        }
    }

    private ProductSalesStat findStatById(ProductStatNode head, String pid) {
        if (pid == null || pid.isEmpty()) {
            return null;
        }
        ProductStatNode curr = head;
        while (curr != null) {
            if (curr.data.productId != null && curr.data.productId.equalsIgnoreCase(pid)) {
                return curr.data;
            }
            curr = curr.next;
        }
        return null;
    }

    private ProductSalesStat findStatByName(ProductStatNode head, String pname) {
        if (pname == null || pname.isEmpty()) {
            return null;
        }
        ProductStatNode curr = head;
        while (curr != null) {
            if (curr.data.productName != null && curr.data.productName.equalsIgnoreCase(pname)) {
                return curr.data;
            }
            curr = curr.next;
        }
        return null;
    }

    private void mergeSortProductStats(ProductSalesStat[] arr, int left, int right) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortProductStats(arr, left, mid);
        mergeSortProductStats(arr, mid + 1, right);
        mergeProductStats(arr, left, mid, right);
    }

    private void mergeProductStats(ProductSalesStat[] arr, int left, int mid, int right) {
        int n1 = mid - left + 1;
        int n2 = right - mid;
        ProductSalesStat[] leftArr = new ProductSalesStat[n1];
        ProductSalesStat[] rightArr = new ProductSalesStat[n2];
        for (int i = 0; i < n1; i++) {
            leftArr[i] = arr[left + i];
        }
        for (int j = 0; j < n2; j++) {
            rightArr[j] = arr[mid + 1 + j];
        }
        int i = 0, j = 0, k = left;
        while (i < n1 && j < n2) {
            if (compareProductStats(leftArr[i], rightArr[j]) <= 0) {
                arr[k++] = leftArr[i++];
            } else {
                arr[k++] = rightArr[j++];
            }
        }
        while (i < n1) {
            arr[k++] = leftArr[i++];
        }
        while (j < n2) {
            arr[k++] = rightArr[j++];
        }
    }

    private int compareProductStats(ProductSalesStat a, ProductSalesStat b) {
        boolean aSold = a.qtySold > 0;
        boolean bSold = b.qtySold > 0;
        if (aSold != bSold) {
            return aSold ? -1 : 1;
        }
        int profitCmp = b.netProfit.compareTo(a.netProfit);
        if (profitCmp != 0) {
            return profitCmp;
        }
        int revCmp = b.totalRevenue.compareTo(a.totalRevenue);
        if (revCmp != 0) {
            return revCmp;
        }
        if (a.qtySold != b.qtySold) {
            return a.qtySold > b.qtySold ? -1 : 1;
        }
        String nameA = a.productName == null ? "" : a.productName;
        String nameB = b.productName == null ? "" : b.productName;
        return nameA.compareToIgnoreCase(nameB);
    }

    private String[][] fetchProductSalesPerformanceRows(String fromDate, String toDate) throws SQLException {
        Product[] activeProducts = new ProductManager().getAllProducts();
        ProductStatNode head = null;
        ProductStatNode tail = null;
        int totalCount = 0;

        for (int i = 0; i < activeProducts.length; i++) {
            Product p = activeProducts[i];
            String pid = p.getProductId() == null ? "" : p.getProductId().trim();
            String pname = p.getName() == null ? "Unnamed Product" : p.getName().trim();
            ProductStatNode node = new ProductStatNode(new ProductSalesStat(pid, pname, p.getQuantity()));
            if (head == null) {
                head = node;
                tail = node;
            } else {
                tail.next = node;
                tail = node;
            }
            totalCount++;
        }

        boolean filterByDate = fromDate != null && !fromDate.trim().isEmpty();
        String whereClause = filterByDate
                ? "WHERE date(s.sale_date, 'localtime') BETWEEN ? AND ? "
                : "";

        String salesSql =
                "SELECT COALESCE(CAST(si.product_id AS TEXT), '') AS pid, "
                + "TRIM(COALESCE(si.product_name, '')) AS pname, "
                + "COALESCE(SUM(si.quantity), 0) AS sold_qty, "
                + "COALESCE(SUM(CAST(si.line_total AS REAL)), 0) AS rev, "
                + "COALESCE(SUM(CAST(si.line_total AS REAL) - (CAST(si.unit_cost_at_sale AS REAL) * si.quantity)), 0) AS prof "
                + "FROM sale_items si "
                + "INNER JOIN sales s ON si.sale_id = s.sale_id "
                + whereClause
                + "GROUP BY COALESCE(CAST(si.product_id AS TEXT), ''), LOWER(TRIM(COALESCE(si.product_name, '')))";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(salesSql)) {
            if (filterByDate) {
                stmt.setString(1, fromDate.trim());
                stmt.setString(2, toDate.trim());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String pid = rs.getString("pid").trim();
                    String pname = rs.getString("pname").trim();
                    int qty = rs.getInt("sold_qty");
                    BigDecimal rev = BigDecimal.valueOf(rs.getDouble("rev"));
                    BigDecimal prof = BigDecimal.valueOf(rs.getDouble("prof"));

                    ProductSalesStat target = findStatById(head, pid);
                    if (target == null) {
                        target = findStatByName(head, pname);
                    }
                    if (target == null) {
                        String displayName = pname.isEmpty() ? ("Product #" + pid) : pname;
                        target = new ProductSalesStat(pid.isEmpty() ? "-" : pid, displayName, 0);
                        ProductStatNode node = new ProductStatNode(target);
                        if (head == null) {
                            head = node;
                            tail = node;
                        } else {
                            tail.next = node;
                            tail = node;
                        }
                        totalCount++;
                    }
                    target.qtySold += qty;
                    target.totalRevenue = target.totalRevenue.add(rev);
                    target.netProfit = target.netProfit.add(prof);
                }
            }
        }

        if (totalCount == 0) {
            return new String[0][6];
        }

        ProductSalesStat[] allStats = new ProductSalesStat[totalCount];
        ProductStatNode curr = head;
        int idx = 0;
        while (curr != null) {
            allStats[idx++] = curr.data;
            curr = curr.next;
        }
        if (totalCount > 1) {
            mergeSortProductStats(allStats, 0, totalCount - 1);
        }

        int soldCount = 0;
        for (int i = 0; i < totalCount; i++) {
            if (allStats[i].qtySold > 0) {
                soldCount++;
            }
        }

        int topCount;
        int avgCount;
        if (soldCount == 0) {
            topCount = 0;
            avgCount = 0;
        } else if (totalCount <= 5) {
            if (soldCount == 1) {
                topCount = 1;
                avgCount = 0;
            } else if (soldCount == 2) {
                topCount = 1;
                avgCount = totalCount > 2 ? 1 : 0;
            } else if (totalCount > soldCount) {
                topCount = soldCount - 1;
                avgCount = 1;
            } else {
                topCount = soldCount - 2;
                avgCount = 1;
            }
        } else {
            topCount = Math.min(5, soldCount);
            int remainingSold = soldCount - topCount;
            int minSoldShare = remainingSold > 5 ? 5 : remainingSold / 2;
            avgCount = Math.max(0, remainingSold - minSoldShare);
        }

        String[][] rows = new String[totalCount][6];
        int rowIndex = 0;

        for (int i = 0; i < topCount; i++) {
            rows[rowIndex++] = buildPerformanceRow("TOP #" + (i + 1), allStats[i], "TOP 5 BEST SELLING");
        }

        for (int i = topCount; i < topCount + avgCount; i++) {
            rows[rowIndex++] = buildPerformanceRow("AVG #" + (i + 1), allStats[i], "AVERAGE SELLING");
        }

        for (int i = topCount + avgCount; i < totalCount; i++) {
            rows[rowIndex++] = buildPerformanceRow("MIN #" + (i + 1), allStats[i], "MINIMUM SELLING");
        }

        return rows;
    }
    
    private String[] buildPerformanceRow(String rankLabel, ProductSalesStat s, String tierLabel) {
        String details = s.productName
                + " | Sold: " + s.qtySold + " unit(s)"
                + " | Stock Left: " + s.currentStock;
        return new String[]{
            rankLabel,
            s.productId,
            details,
            formatDecimal(s.totalRevenue),
            tierLabel,
            formatDecimal(s.netProfit)
        };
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
        String salesSql = "SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM sales "
                + "WHERE date(sale_date, 'localtime') = date('now', 'localtime')";
        String cogsSql = "SELECT COALESCE(SUM(si.quantity * CAST(si.unit_cost_at_sale AS REAL)), 0) "
                + "FROM sale_items si "
                + "JOIN sales s ON si.sale_id = s.sale_id "
                + "WHERE date(s.sale_date, 'localtime') = date('now', 'localtime')";
        String purchasesSql = "SELECT COALESCE(SUM(CAST(total_amount AS REAL)), 0) "
                + "FROM purchases "
                + "WHERE date(purchase_date, 'localtime') = date('now', 'localtime')";
        String duesSql = "SELECT COALESCE(SUM(CAST(balance_due AS REAL)), 0) "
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

    public String[][] getReportRows(String reportType, String fromDate, String toDate)
            throws SQLException {
        validateDateRange(fromDate, toDate);
        String type = reportType == null ? "Sales Report" : reportType.trim();
        if ("Product Sales Performance".equalsIgnoreCase(type)) {
            return fetchProductSalesPerformanceRows(fromDate, toDate);
        }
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
        String sql = "SELECT date(s.sale_date, 'localtime') AS dt, "
                + "'S-' || s.sale_id AS inv, "
                + "CASE WHEN COALESCE(s.customer_name, '') <> '' AND COALESCE(s.customer_phone, '') <> '' "
                + "THEN s.customer_name || ' (' || s.customer_phone || ') - ' || COUNT(si.sale_item_id) || ' item(s)' "
                + "WHEN COALESCE(s.customer_name, '') <> '' "
                + "THEN s.customer_name || ' - ' || COUNT(si.sale_item_id) || ' item(s)' "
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
        String whereClause = filterByDate ? "WHERE date(p.purchase_date, 'localtime') BETWEEN ? AND ? " : "";
        String countSql = "SELECT COUNT(*) FROM purchases p " + whereClause;
        String sql = "SELECT date(p.purchase_date, 'localtime') AS dt, "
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
                + "CASE WHEN COALESCE(s.customer_phone, '') <> '' "
                + "THEN s.customer_name || ' (' || s.customer_phone || ')' "
                + "ELSE s.customer_name END AS party, "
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
            rows[i][3] = formatMoney(stockValue.toPlainString());
            rows[i][4] = p.getQuantity() == 0 ? "Out of Stock" : "Low Stock";
            rows[i][5] = "Reorder Needed";
        }
        return rows;
    }

    private int getCount(Connection connection, String countSql, boolean filterByDate, String fromDate, String toDate) throws SQLException {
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