package com.example.product.service;

import com.example.product.entity.*;
import com.example.product.event.ProductEventProducer;
import com.example.product.repository.*;
import com.example.product.web.dto.ProductRequest;
import com.example.product.web.dto.ProductResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductEventProducer productEventProducer;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
                          InventoryRepository inventoryRepository, ProductEventProducer productEventProducer) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.inventoryRepository = inventoryRepository;
        this.productEventProducer = productEventProducer;
    }

    public ProductResponse getById(String id) {
        ProductEntity p = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        int available = inventoryRepository.findById(id).map(InventoryEntity::getAvailable).orElse(0);
        return toResponse(p, available);
    }

    public List<ProductResponse> list(String categoryId, String search) {
        List<ProductEntity> list = categoryId != null && !categoryId.isBlank()
                ? productRepository.findByCategoryId(categoryId)
                : search != null && !search.isBlank()
                ? productRepository.findByNameContainingIgnoreCase(search)
                : productRepository.findAll();
        return list.stream()
                .map(p -> toResponse(p, inventoryRepository.findById(p.getId()).map(InventoryEntity::getAvailable).orElse(0)))
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        // Ensure category exists if categoryId is provided
        if (request.categoryId() != null && !request.categoryId().isBlank()) {
            categoryRepository.findById(request.categoryId()).orElseGet(() -> {
                CategoryEntity cat = new CategoryEntity();
                cat.setId(request.categoryId());
                cat.setName("Category " + request.categoryId());
                return categoryRepository.save(cat);
            });
        }
        ProductEntity p = new ProductEntity();
        p.setId(UUID.randomUUID().toString());
        p.setCategoryId(request.categoryId());
        p.setName(request.name());
        p.setDescription(request.description());
        p.setUnitPrice(request.unitPrice());
        productRepository.save(p);
        InventoryEntity inv = new InventoryEntity();
        inv.setProductId(p.getId());
        int qty = request.stockQuantity() != null ? request.stockQuantity() : 0;
        inv.setQuantity(qty);
        inventoryRepository.save(inv);
        productEventProducer.publishProductUpdated(p.getId(), Map.of(
            "productId", p.getId(), "name", p.getName(), "unitPrice", p.getUnitPrice()
        ));
        return toResponse(p, qty);
    }

    @Transactional
    public ProductResponse update(String id, ProductRequest request) {
        ProductEntity p = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        if (request.name() != null) p.setName(request.name());
        if (request.description() != null) p.setDescription(request.description());
        if (request.unitPrice() != null) p.setUnitPrice(request.unitPrice());
        if (request.categoryId() != null && !request.categoryId().isBlank()) {
            // Ensure category exists
            categoryRepository.findById(request.categoryId()).orElseGet(() -> {
                CategoryEntity cat = new CategoryEntity();
                cat.setId(request.categoryId());
                cat.setName("Category " + request.categoryId());
                return categoryRepository.save(cat);
            });
            p.setCategoryId(request.categoryId());
        }
        productRepository.save(p);
        if (request.stockQuantity() != null) {
            inventoryRepository.findById(id).ifPresent(inv -> {
                inv.setQuantity(request.stockQuantity());
                inventoryRepository.save(inv);
            });
        }
        productEventProducer.publishProductUpdated(p.getId(), Map.of(
            "productId", p.getId(), "name", p.getName(), "unitPrice", p.getUnitPrice()
        ));
        int available = inventoryRepository.findById(id).map(InventoryEntity::getAvailable).orElse(0);
        return toResponse(p, available);
    }

    public void delete(String id) {
        productRepository.deleteById(id);
    }

    private static ProductResponse toResponse(ProductEntity p, int available) {
        return new ProductResponse(p.getId(), p.getCategoryId(), p.getName(), p.getDescription(), p.getUnitPrice(), available);
    }
}
