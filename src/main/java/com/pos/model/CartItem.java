package com.pos.model;

public class CartItem {

    private int productId;
    private String productCode;
    private String productName;
    private double price;
    private int quantity;

    public CartItem(int productId,
                    String productCode,
                    String productName,
                    double price,
                    int quantity) {
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public String getProductName() {
        return productName;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getSubtotal() {
        return price * quantity;
    }
}
