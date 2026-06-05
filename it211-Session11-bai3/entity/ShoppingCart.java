package com.example.demo.bai3.entity;

import java.util.List;

public class ShoppingCart {

    private String userId;
    private List<CartItem> items;

    public ShoppingCart(String userId, List<CartItem> items) {
        this.userId = userId;
        this.items = items;
    }

    public String getUserId() {
        return userId;
    }

    public List<CartItem> getItems() {
        return items;
    }
}