package com.tienda.tpv.service;

import com.tienda.tpv.config.DatabaseConnection;
import com.tienda.tpv.model.Product;
import com.tienda.tpv.repository.ProductRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ProductService {
    private final ProductRepository productRepository = new ProductRepository();

    public void registerProduct(Product product) throws SQLException {
        validateProduct(product);
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (productRepository.existsByCode(connection, product.getCode())) {
                throw new IllegalArgumentException("El codigo ya existe");
            }
            product.setActive(true);
            productRepository.save(connection, product);
        }
    }

    public List<Product> listActiveProducts() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return productRepository.findAllActive(connection);
        }
    }

    public Optional<Product> findByCode(String code) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return productRepository.findByCode(connection, code);
        }
    }

    public boolean updateProduct(Product product) throws SQLException {
        validateProduct(product);
        try (Connection connection = DatabaseConnection.getConnection()) {
            return productRepository.updateProduct(connection, product);
        }
    }

    private void validateProduct(Product product) {
        if (product.getCode() == null || product.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("El codigo es obligatorio");
        }
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio no puede ser negativo");
        }
        if (product.getStock() < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }
    }
}
