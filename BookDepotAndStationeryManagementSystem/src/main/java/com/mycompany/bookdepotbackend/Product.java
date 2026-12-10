/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;
import java.math.BigDecimal;

public class Product {
    private final String productId;
    private final String barcode;
    private final String name;
    private final String category;
    private final String brand;
    private final int quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal averageCost;
    private final int reorderLevel;

    // Old constructor: existing CLI code ko abhi break nahi karega
    public Product(
            String productId,
            String barcode,
            String name,
            String category,
            String brand,
            int quantity,
            BigDecimal unitPrice) {

        this(productId, barcode, name, category, brand, quantity,
                unitPrice, BigDecimal.ZERO, 5);
    }

    // New constructor: GUI Product form ke complete data ke liye
    public Product(String productId,String barcode,String name,String category,String brand,int quantity,BigDecimal unitPrice,BigDecimal averageCost,int reorderLevel) {
        this.productId = productId;
        this.barcode = barcode;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.averageCost = averageCost;
        this.reorderLevel = reorderLevel;
    }
    public String getProductId() {
        return productId;
    }
    public String getBarcode() {
        return barcode;
    }
    public String getName() {
        return name;
    }
    public String getCategory() {
        return category;
    }
    public String getBrand() {
        return brand;
    }
    public int getQuantity() {
        return quantity;
    }
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
    public BigDecimal getAverageCost() {
        return averageCost;
    }
    public int getReorderLevel() {
        return reorderLevel;
    }
}