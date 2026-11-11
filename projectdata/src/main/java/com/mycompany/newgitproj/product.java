/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.newgitproj;

/**
 *
 * @author suban
 */


import java.math.BigDecimal;

public class product {

    private final String productId;
    private final String barcode;
    private final String name;
    private final String category;
    private final String brand;
    private final int quantity;
    private final BigDecimal unitPrice;

    public product(
            String productId,
            String barcode,
            String name,
            String category,
            String brand,
            int quantity,
            BigDecimal unitPrice) {

        this.productId = productId;
        this.barcode = barcode;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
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
}