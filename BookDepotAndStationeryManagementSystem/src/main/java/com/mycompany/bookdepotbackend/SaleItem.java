/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotbackend;
import java.math.BigDecimal;

public class SaleItem {
    private final Product product;
    private int quantity;
    public SaleItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }
    public Product getProduct() {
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