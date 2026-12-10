/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;

import java.awt.Component;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.TableModel;

public class ReceiptPrinter {
    private static final int WIDTH = 42;
    private static final String SHOP_NAME = "AL-BADR BOOK DEPOT (CHINARI)";
    private static final String LINE = "-".repeat(WIDTH);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy  hh:mm a");
    private static final DateTimeFormatter FILE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss");
    private static final Path RECEIPT_FOLDER = Path.of(System.getProperty("user.home"), "BookDepotData", "Receipts");
    private static final Path REPORT_FOLDER = Path.of(System.getProperty("user.home"), "BookDepotData", "Reports");

    public static String createSaleReceipt(int receiptNumber, SaleItem[] items, BigDecimal total) {
        return createSaleReceipt(receiptNumber, "Walk in", "", items, BigDecimal.ZERO, total, total);
    }

    public static String createSaleReceipt(int receiptNumber, SaleItem[] items, BigDecimal discount, BigDecimal total) {
        return createSaleReceipt(receiptNumber, "Walk in", "", items, discount, total, total);
    }

    public static String createSaleReceipt(
            int receiptNumber,
            String customerName,
            String customerPhone,
            SaleItem[] items,
            BigDecimal discount,
            BigDecimal total,
            BigDecimal cashReceived) {
        StringBuilder receipt = new StringBuilder();
        addCentered(receipt, SHOP_NAME);
        addCentered(receipt, "SALES RECEIPT");
        addLine(receipt, LINE);
        addLine(receipt, "Receipt No: S-" + receiptNumber);
        addLine(receipt, "Date: " + LocalDateTime.now().format(DATE_FORMAT));
        addLine(receipt, "Customer: " + (customerName == null || customerName.trim().isEmpty() ? "Walk in" : customerName.trim()));
        if (customerPhone != null && !customerPhone.trim().isEmpty()) {
            addLine(receipt, "Phone: " + customerPhone.trim());
        }
        addLine(receipt, LINE);
        for (int i = 0; i < items.length; i++) {
            SaleItem item = items[i];
            Product product = item.getProduct();
            addWrapped(receipt, product.getName());
            addLine(receipt, "Product ID: " + product.getProductId());
            addLine(receipt, "Qty: " + item.getQuantity() + " x Rs. " + money(product.getUnitPrice()));
            addLine(receipt, "Subtotal: Rs. " + money(item.getLineTotal()));
            addLine(receipt, "");
        }
        addLine(receipt, LINE);
        if (discount != null && discount.signum() > 0) {
            addLine(receipt, "Discount: Rs. " + money(discount));
        }
        addLine(receipt, "TOTAL PAYABLE: Rs. " + money(total));
        addLine(receipt, LINE);

        BigDecimal paid = cashReceived == null ? total : cashReceived;
        if (paid.compareTo(total) < 0) {
            addLine(receipt, "Cash Paid: Rs. " + money(paid));
            addLine(receipt, "Balance Due: Rs. " + money(total.subtract(paid)));
        } else {
            addLine(receipt, "Cash Received: Rs. " + money(paid));
            addLine(receipt, "Change Due: Rs. " + money(paid.subtract(total)));
        }
        addLine(receipt, LINE);
        addCentered(receipt, "Thank you for shopping!");
        addCentered(receipt, "Please visit again.");
        return receipt.toString();
    }

    public static String createPurchaseVoucher(int voucherNumber, String supplierName, PurchaseItem[] items, BigDecimal total) {
        StringBuilder receipt = new StringBuilder();
        addCentered(receipt, SHOP_NAME);
        addCentered(receipt, "PURCHASE VOUCHER");
        addLine(receipt, LINE);
        addLine(receipt, "Voucher No: P-" + voucherNumber);
        addLine(receipt, "Date: " + LocalDateTime.now().format(DATE_FORMAT));
        addLine(receipt, "Supplier: " + (supplierName == null || supplierName.trim().isEmpty() ? "N/A" : supplierName.trim()));
        addLine(receipt, LINE);
        for (int i = 0; i < items.length; i++) {
            PurchaseItem item = items[i];
            Product product = item.getProduct();
            addWrapped(receipt, product.getName());
            addLine(receipt, "Product ID: " + product.getProductId());
            addLine(receipt, "Qty: " + item.getQuantity() + " x Rs. " + money(item.getUnitCost()));
            addLine(receipt, "Subtotal: Rs. " + money(item.getSubtotal()));
            addLine(receipt, "");
        }
        addLine(receipt, LINE);
        addLine(receipt, "TOTAL PURCHASE: Rs. " + money(total));
        addLine(receipt, LINE);
        return receipt.toString();
    }

    public static String createReturnReceipt(
            int saleId,
            String customerName,
            String productId,
            String productName,
            int returnQty,
            BigDecimal salePrice,
            BigDecimal refundValue,
            BigDecimal cashRefund,
            String reason) {
        StringBuilder receipt = new StringBuilder();
        addCentered(receipt, SHOP_NAME);
        addCentered(receipt, "CUSTOMER RETURN SLIP");
        addLine(receipt, LINE);
        addLine(receipt, "Original Invoice: S-" + saleId);
        addLine(receipt, "Date: " + LocalDateTime.now().format(DATE_FORMAT));
        addLine(receipt, "Customer: " + (customerName == null || customerName.trim().isEmpty() ? "Walk in" : customerName.trim()));
        addLine(receipt, LINE);
        addWrapped(receipt, productName);
        addLine(receipt, "Product ID: " + productId);
        addLine(receipt, "Returned Qty: " + returnQty + " x Rs. " + money(salePrice));
        if (reason != null && !reason.trim().isEmpty()) {
            addWrapped(receipt, "Reason: " + reason.trim());
        }
        addLine(receipt, LINE);
        addLine(receipt, "RETURN VALUE: Rs. " + money(refundValue));
        addLine(receipt, "CASH REFUNDED: Rs. " + money(cashRefund));
        BigDecimal dueAdjusted = refundValue.subtract(cashRefund);
        if (dueAdjusted.signum() > 0) {
            addLine(receipt, "DUE ADJUSTED: Rs. " + money(dueAdjusted));
        }
        addLine(receipt, LINE);
        addCentered(receipt, "Goods received back in stock.");
        return receipt.toString();
    }

    /**
     * Common handler for text-based receipts & vouchers.
     */
    public static void showAndHandleReceipt(
            Component parent,
            String dialogTitle,
            String filePrefix,
            int documentNumber,
            String receiptText) {
        String[] options = {"Both (PDF + Print)", "Save PDF Only", "Print Only", "Close"};
        int action = JOptionPane.showOptionDialog(
                parent,
                receiptText,
                dialogTitle,
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]);

        if (action == 0 || action == 1) {
            try {
                File pdfFile = saveReceiptPdf(filePrefix, documentNumber, receiptText);
                openPdf(pdfFile);
            } catch (IOException ioEx) {
                JOptionPane.showMessageDialog(parent, "PDF could not be saved:\n" + ioEx.getMessage(), "PDF Warning", JOptionPane.WARNING_MESSAGE);
            }
        }

        if (action == 0 || action == 2) {
            try {
                printOnPrinter(receiptText);
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(parent, "Printing failed:\n" + e.getMessage(), "Print Warning", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Common handler for JTable-based reports (Inventory Report, Sales/Stock Reports, etc.).
     */
    public static void handleTableReport(
            Component parent,
            String reportTitle,
            String filePrefix,
            JTable table) {
        if (table == null || table.getRowCount() == 0) {
            JOptionPane.showMessageDialog(parent, "No records available in the table to print or export.", "Empty Report", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] options = {"Both (PDF + Print)", "Save PDF Only", "Print Only", "Close"};
        int action = JOptionPane.showOptionDialog(
                parent,
                "Choose how you want to output \"" + reportTitle + "\" (" + table.getRowCount() + " rows):",
                reportTitle,
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (action == 0 || action == 1) {
            try {
                File pdfFile = saveTableReportPdf(reportTitle, filePrefix, table);
                JOptionPane.showMessageDialog(parent, "PDF Report saved at:\n" + pdfFile.getAbsolutePath(), "PDF Saved", JOptionPane.INFORMATION_MESSAGE);
                openPdf(pdfFile);
            } catch (IOException ioEx) {
                JOptionPane.showMessageDialog(parent, "Could not save PDF report:\n" + ioEx.getMessage(), "PDF Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        if (action == 0 || action == 2) {
            try {
                boolean printed = table.print(
                        JTable.PrintMode.FIT_WIDTH,
                        new MessageFormat("Al-Badr Book Depot - " + reportTitle),
                        new MessageFormat("Page {0}"));
                if (printed) {
                    JOptionPane.showMessageDialog(parent, reportTitle + " sent to printer successfully.", "Printed", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(parent, "Could not print report:\n" + e.getMessage(), "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static File saveTableReportPdf(String reportTitle, String filePrefix, JTable table) throws IOException {
        Files.createDirectories(REPORT_FOLDER);
        String safePrefix = (filePrefix == null || filePrefix.trim().isEmpty()) ? "Report" : filePrefix.trim();
        String fileName = safePrefix + "_" + LocalDateTime.now().format(FILE_TIME_FORMAT) + ".pdf";
        Path pdfPath = REPORT_FOLDER.resolve(fileName);

        TableModel model = table.getModel();
        int cols = model.getColumnCount();
        int rows = model.getRowCount();

        int[] colChars = new int[cols];
        int totalChars = 0;
        for (int c = 0; c < cols; c++) {
            String header = model.getColumnName(c);
            int maxLen = header == null ? 6 : header.length();
            for (int r = 0; r < rows; r++) {
                Object val = model.getValueAt(r, c);
                int len = val == null ? 0 : val.toString().trim().length();
                if (len > maxLen) {
                    maxLen = len;
                }
            }
            colChars[c] = Math.min(maxLen + 2, 28);
            totalChars += colChars[c];
        }

        // Landscape A4: 842 x 595 pt (usable width = 786 pt -> max ~160 chars at 8pt Courier)
        int maxTotalChars = 158;
        if (totalChars > maxTotalChars && totalChars > 0) {
            for (int c = 0; c < cols; c++) {
                colChars[c] = Math.max(6, (colChars[c] * maxTotalChars) / totalChars);
            }
        }

        int pageWidth = 842;
        int pageHeight = 595;
        int leftMargin = 28;
        int rowHeight = 15;
        int rowsPerPage = 29;
        int numPages = Math.max(1, (int) Math.ceil((double) rows / rowsPerPage));

        String[] pageStreams = new String[numPages];
        String generatedTime = LocalDateTime.now().format(DATE_FORMAT);

        for (int p = 0; p < numPages; p++) {
            StringBuilder sb = new StringBuilder();
            int y = pageHeight - 36;

            sb.append("BT /F2 13 Tf ").append(leftMargin).append(" ").append(y)
              .append(" Td (").append(escapePdfText(SHOP_NAME)).append(") Tj ET\n");
            y -= 18;

            String subHeader = reportTitle + "   |   Generated: " + generatedTime
                    + "   |   Page " + (p + 1) + " of " + numPages;
            sb.append("BT /F1 9 Tf ").append(leftMargin).append(" ").append(y)
              .append(" Td (").append(escapePdfText(subHeader)).append(") Tj ET\n");
            y -= 12;

            // Top divider line
            sb.append("0.6 w ").append(leftMargin).append(" ").append(y)
              .append(" m ").append(pageWidth - leftMargin).append(" ").append(y).append(" l S\n");
            y -= 14;

            // Column headers
            int x = leftMargin;
            for (int c = 0; c < cols; c++) {
                String hText = fitText(model.getColumnName(c), colChars[c] - 1);
                sb.append("BT /F2 8 Tf ").append(x).append(" ").append(y)
                  .append(" Td (").append(escapePdfText(hText)).append(") Tj ET\n");
                x += (int) (colChars[c] * 4.8);
            }
            y -= 6;

            sb.append("0.6 w ").append(leftMargin).append(" ").append(y)
              .append(" m ").append(pageWidth - leftMargin).append(" ").append(y).append(" l S\n");
            y -= 14;

            int startRow = p * rowsPerPage;
            int endRow = Math.min(startRow + rowsPerPage, rows);
            for (int r = startRow; r < endRow; r++) {
                x = leftMargin;
                for (int c = 0; c < cols; c++) {
                    Object val = model.getValueAt(r, c);
                    String cellText = fitText(val == null ? "" : val.toString().trim(), colChars[c] - 1);
                    sb.append("BT /F1 8 Tf ").append(x).append(" ").append(y)
                      .append(" Td (").append(escapePdfText(cellText)).append(") Tj ET\n");
                    x += (int) (colChars[c] * 4.8);
                }
                y -= rowHeight;
            }

            // Bottom divider line
            sb.append("0.4 w ").append(leftMargin).append(" 34 m ")
              .append(pageWidth - leftMargin).append(" 34 l S\n");
            sb.append("BT /F1 8 Tf ").append(leftMargin).append(" 22 Td (")
              .append(escapePdfText("Total Records: " + rows)).append(") Tj ET\n");

            pageStreams[p] = sb.toString();
        }

        int totalObjs = 5 + (2 * numPages);
        int[] offsets = new int[totalObjs];
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writeAscii(out, "%PDF-1.4\n");

        offsets[1] = out.size();
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < numPages; p++) {
            kids.append(5 + (2 * p)).append(" 0 R ");
        }
        offsets[2] = out.size();
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [ " + kids + "] /Count " + numPages + " >>\nendobj\n");

        offsets[3] = out.size();
        writeAscii(out, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        offsets[4] = out.size();
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold >>\nendobj\n");

        for (int p = 0; p < numPages; p++) {
            int pageObjId = 5 + (2 * p);
            int streamObjId = 6 + (2 * p);
            byte[] streamBytes = pageStreams[p].getBytes(StandardCharsets.US_ASCII);

            offsets[pageObjId] = out.size();
            writeAscii(out, pageObjId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + pageWidth + " " + pageHeight
                    + "] /Contents " + streamObjId + " 0 R /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> >>\nendobj\n");

            offsets[streamObjId] = out.size();
            writeAscii(out, streamObjId + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
            out.write(streamBytes);
            writeAscii(out, "\nendstream\nendobj\n");
        }

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + totalObjs + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i < totalObjs; i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets[i]));
        }

        writeAscii(out, "trailer\n<< /Size " + totalObjs + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        Files.write(pdfPath, out.toByteArray());
        return pdfPath.toFile();
    }

    public static File saveSaleReceiptPdf(int receiptNumber, String receiptText) throws IOException {
        return saveReceiptPdf("Receipt_S-", receiptNumber, receiptText);
    }

    public static File saveReceiptPdf(String filePrefix, int documentNumber, String receiptText) throws IOException {
        Files.createDirectories(RECEIPT_FOLDER);
        String safePrefix = (filePrefix == null || filePrefix.trim().isEmpty()) ? "Doc_" : filePrefix.trim();
        Path pdfPath = RECEIPT_FOLDER.resolve(safePrefix + documentNumber + ".pdf");
        String[] lines = receiptText.split("\\R", -1);

        int pageWidth = 310;
        int lineHeight = 14;
        int pageHeight = Math.max(400, 70 + (lines.length * lineHeight));

        StringBuilder stream = new StringBuilder();
        int y = pageHeight - 34;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line != null && !line.isEmpty()) {
                boolean bold = i <= 1
                        || line.startsWith("Receipt No:")
                        || line.startsWith("Voucher No:")
                        || line.startsWith("Original Invoice:")
                        || line.startsWith("Customer:")
                        || line.startsWith("Supplier:")
                        || line.startsWith("TOTAL PAYABLE:")
                        || line.startsWith("TOTAL PURCHASE:")
                        || line.startsWith("CASH REFUNDED:")
                        || line.startsWith("Balance Due:");
                String font = bold ? "/F2" : "/F1";
                int fontSize = (i == 0) ? 10 : 9;
                stream.append("BT ").append(font).append(" ").append(fontSize)
                      .append(" Tf 18 ").append(y).append(" Td (")
                      .append(escapePdfText(line)).append(") Tj ET\n");
            }
            y -= lineHeight;
        }

        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int[] offsets = new int[7];

        writeAscii(out, "%PDF-1.4\n");

        offsets[1] = out.size();
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets[2] = out.size();
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets[3] = out.size();
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                + pageWidth + " " + pageHeight
                + "] /Contents 6 0 R /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> >>\nendobj\n");

        offsets[4] = out.size();
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        offsets[5] = out.size();
        writeAscii(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold >>\nendobj\n");

        offsets[6] = out.size();
        writeAscii(out, "6 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        out.write(streamBytes);
        writeAscii(out, "\nendstream\nendobj\n");

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 7\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i <= 6; i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets[i]));
        }

        writeAscii(out, "trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        Files.write(pdfPath, out.toByteArray());
        return pdfPath.toFile();
    }

    public static void openPdf(File pdfFile) {
        if (pdfFile != null && pdfFile.exists() && Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(pdfFile);
            } catch (IOException ignored) {
            }
        }
    }

    public static boolean printOnPrinter(String receiptText)
            throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Al-Badr Book Depot Receipt");
        String[] lines = receiptText.split("\\R", -1);
        job.setPrintable((Graphics graphics, java.awt.print.PageFormat pageFormat,
                int pageIndex) -> {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
            FontMetrics metrics = graphics2D.getFontMetrics();
            int lineHeight = metrics.getHeight();
            int linesPerPage = Math.max(1, (int) (pageFormat.getImageableHeight() / lineHeight));
            int start = pageIndex * linesPerPage;
            if (start >= lines.length) {
                graphics2D.dispose();
                return Printable.NO_SUCH_PAGE;
            }
            graphics2D.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            int y = metrics.getAscent();
            int end = Math.min(start + linesPerPage, lines.length);
            for (int i = start; i < end; i++) {
                graphics2D.drawString(lines[i], 0, y);
                y += lineHeight;
            }
            graphics2D.dispose();
            return Printable.PAGE_EXISTS;
        });
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    private static void addCentered(StringBuilder text, String line) {
        int padding = Math.max(0, (WIDTH - line.length()) / 2);
        addLine(text, " ".repeat(padding) + line);
    }

    private static void addWrapped(StringBuilder text, String line) {
        String remaining = line == null ? "" : line.trim();
        while (remaining.length() > WIDTH) {
            int splitAt = remaining.lastIndexOf(' ', WIDTH);
            if (splitAt < 1) {
                splitAt = WIDTH;
            }
            addLine(text, remaining.substring(0, splitAt));
            remaining = remaining.substring(splitAt).trim();
        }
        addLine(text, remaining);
    }

    private static void addLine(StringBuilder text, String line) {
        text.append(line).append(System.lineSeparator());
    }

    private static String money(BigDecimal amount) {
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String fitText(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (maxChars <= 2 || text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars - 2) + "..";
    }

    private static String escapePdfText(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch < 32 || ch > 126) {
                sb.append(' ');
            } else if (ch == '\\' || ch == '(' || ch == ')') {
                sb.append('\\').append(ch);
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static void writeAscii(ByteArrayOutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.US_ASCII));
    }
}