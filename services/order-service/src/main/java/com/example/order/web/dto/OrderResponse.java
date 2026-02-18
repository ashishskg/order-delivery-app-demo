package com.example.order.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(
    String id,
    String userId,
    String status,
    BigDecimal total,
    List<OrderItemDto> items
) {
    public record OrderItemDto(String productId, int quantity, BigDecimal price) {}
}
