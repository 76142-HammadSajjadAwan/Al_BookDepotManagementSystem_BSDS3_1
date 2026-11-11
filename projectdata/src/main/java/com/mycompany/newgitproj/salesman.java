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

public class salesman {

    private final product product;
    private int quantity;

    public salesman(product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void increaseQuantity(int amount) {
        quantity += amount;
    }

    public BigDecimal getLineTotal() {
        return product.getUnitPrice()
                .multiply(BigDecimal.valueOf(quantity));
    }
}