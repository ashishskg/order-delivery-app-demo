package com.example.product.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ProductRequest(
    String categoryId,
    @NotBlank String name,
    String description,
    @NotNull @DecimalMin("0") BigDecimal unitPrice,
    @Min(0) Integer stockQuantity
) {}
