package com.example.demo.bai3.repository;

import java.util.Optional;

public interface ProductRepository {

    Optional<Product> findById(String productId);
}