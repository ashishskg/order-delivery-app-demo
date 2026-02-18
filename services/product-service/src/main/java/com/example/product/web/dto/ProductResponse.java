package com.example.product.web.dto;

import java.math.BigDecimal;

public record ProductResponse(
    String id,
    String categoryId,
    String name,
    String description,
    BigDecimal unitPrice,
    int availableQuantity
) {}
