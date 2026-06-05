package com.example.demo.bai3.service;

import java.util.ArrayList;
import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(String userId, String productId, int quantity) {
        validatePositiveQuantity(quantity);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId, new ArrayList<>()));

        Optional<CartItem> existingItemOpt = cart.getItems()
                .stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();

            int newQuantity = existingItem.getQuantity() + quantity;

            if (newQuantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Insufficient stock");
            }

            existingItem.setQuantity(newQuantity);

            // Luôn dùng giá hiện hành
            existingItem.setPrice(product.getPrice());
        } else {
            if (quantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Insufficient stock");
            }

            CartItem newItem = new CartItem(productId, quantity, product.getPrice());
            cart.getItems().add(newItem);
        }

        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(String userId, String productId, int quantity) {
        validatePositiveQuantity(quantity);

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Insufficient stock");
        }

        CartItem item = cart.getItems()
                .stream()
                .filter(cartItem -> cartItem.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product is not in cart"));

        item.setQuantity(quantity);

        // Luôn cập nhật theo giá hiện hành
        item.setPrice(product.getPrice());

        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(String userId, String productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        boolean removed = cart.getItems()
                .removeIf(item -> item.getProductId().equals(productId));

        if (!removed) {
            throw new IllegalArgumentException("Product is not in cart");
        }

        // Không gọi productRepository.findById(productId)
        // vì sản phẩm có thể đã bị xóa khỏi hệ thống,
        // nhưng người dùng vẫn phải xóa được nó khỏi giỏ hàng.
        return cartRepository.save(cart);
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }
}