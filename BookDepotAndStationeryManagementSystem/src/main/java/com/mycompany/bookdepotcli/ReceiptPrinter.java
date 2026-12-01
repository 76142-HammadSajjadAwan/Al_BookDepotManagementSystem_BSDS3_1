/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotcli;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
public class ReceiptPrinter {
    private static final int WIDTH = 42;
    private static final String SHOP_NAME = "AL-BADR BOOK DEPOT (CHINARI)";
    private static final String LINE = "-".repeat(WIDTH);
    private static final DateTimeFormatter DATE_FORMAT =DateTimeFormatter.ofPattern("dd-MM-yyyy  hh:mm a");
    public static String createSaleReceipt(int receiptNumber,SaleItem[] items,BigDecimal total) {
        return createSaleReceipt(receiptNumber, items, BigDecimal.ZERO, total);
    }
    public static String createSaleReceipt(int receiptNumber,SaleItem[] items,BigDecimal discount,BigDecimal total) {
        StringBuilder receipt = new StringBuilder();
        addCentered(receipt, SHOP_NAME);
        addCentered(receipt, "SALES RECEIPT");
        addLine(receipt, LINE);
        addLine(receipt, "Receipt No: " + receiptNumber);
        addLine(receipt, "Date: " + LocalDateTime.now().format(DATE_FORMAT));
        addLine(receipt, LINE);
        for (int i = 0; i < items.length; i++) {
            SaleItem item = items[i];
            Product product = item.getProduct();
            addWrapped(receipt, product.getName());
            addLine(receipt, "Product ID: " + product.getProductId());
            addLine(receipt, "Qty: " + item.getQuantity()  + " x Rs. " + money(product.getUnitPrice()));
            addLine(receipt,  "Subtotal: Rs. " + money(item.getLineTotal()));
            addLine(receipt, "");
        }
        addLine(receipt, LINE);
        if (discount != null && discount.signum() > 0) {
            addLine(receipt, "Discount: Rs. " + money(discount));
        }
        addLine(receipt, "TOTAL PAYABLE: Rs. " + money(total));
        addLine(receipt, LINE);
        addCentered(receipt, "Thank you for shopping!");
        addCentered(receipt, "Please visit again.");
        return receipt.toString();
    }

    public static String createPurchaseVoucher(int voucherNumber,String supplierName,PurchaseItem[] items,BigDecimal total) {
        StringBuilder receipt = new StringBuilder();
        addCentered(receipt, SHOP_NAME);
        addCentered(receipt, "PURCHASE VOUCHER");
        addLine(receipt, LINE);
        addLine(receipt, "Voucher No: " + voucherNumber);
        addLine(receipt, "Date: "+ LocalDateTime.now().format(DATE_FORMAT));
        addLine(receipt, "Supplier: " + supplierName);
        addLine(receipt, LINE);
        for (int i = 0; i < items.length; i++) {
            PurchaseItem item = items[i];
            Product product = item.getProduct();
            addWrapped(receipt, product.getName());
            addLine(receipt, "Product ID: " + product.getProductId());
            addLine(receipt, "Qty: " + item.getQuantity() + " x Rs. " + money(item.getUnitCost()));
            addLine(receipt,"Subtotal: Rs. " + money(item.getSubtotal()));
            addLine(receipt, "");
        }
        addLine(receipt, LINE);
        addLine(receipt, "TOTAL PURCHASE: Rs. " + money(total));
        addLine(receipt, LINE);
        return receipt.toString();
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
                    int linesPerPage = Math.max( 1, (int) (pageFormat.getImageableHeight()/ lineHeight));
                    int start = pageIndex * linesPerPage;
                    if (start >= lines.length) {
                        graphics2D.dispose();
                        return Printable.NO_SUCH_PAGE;
                    }
                    graphics2D.translate( pageFormat.getImageableX(),pageFormat.getImageableY());
                    int y = metrics.getAscent();
                    int end = Math.min(start + linesPerPage,lines.length);
                    for (int i = start; i < end; i++) {graphics2D.drawString(lines[i], 0, y);y += lineHeight;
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
}