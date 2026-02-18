package com.example.product.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory")
public class InventoryEntity {

    @Id
    @Column(name = "product_id", length = 36)
    private String productId;

    @Column(nullable = false)
    private int quantity = 0;

    @Column(nullable = false)
    private int reserved = 0;

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int getReserved() { return reserved; }
    public void setReserved(int reserved) { this.reserved = reserved; }
    public int getAvailable() { return quantity - reserved; }
}
