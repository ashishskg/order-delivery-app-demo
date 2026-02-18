package com.example.order.service;

import java.util.Map;
import com.example.order.entity.OrderEntity;
import com.example.order.entity.OrderItemEntity;
import com.example.order.event.OrderEventProducer;
import com.example.order.repository.OrderRepository;
import com.example.order.web.dto.OrderItemRequest;
import com.example.order.web.dto.OrderRequest;
import com.example.order.web.dto.OrderResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final List<String> VALID_TRANSITIONS = List.of(
        "CREATED -> CANCELLED", "CREATED -> PAID",
        "PAID -> SHIPPED", "SHIPPED -> DELIVERED"
    );

    private final OrderRepository orderRepository;
    private final OrderEventProducer orderEventProducer;

    public OrderService(OrderRepository orderRepository, OrderEventProducer orderEventProducer) {
        this.orderRepository = orderRepository;
        this.orderEventProducer = orderEventProducer;
    }

    @Transactional
    public OrderResponse create(String userId, OrderRequest request) {
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID().toString());
        order.setUserId(userId);
        order.setStatus("CREATED");
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest itemReq : request.items()) {
            OrderItemEntity item = new OrderItemEntity();
            item.setId(UUID.randomUUID().toString());
            item.setOrder(order);
            item.setProductId(itemReq.productId());
            item.setQuantity(itemReq.quantity());
            item.setPrice(itemReq.price());
            order.getItems().add(item);
            total = total.add(itemReq.price().multiply(BigDecimal.valueOf(itemReq.quantity())));
        }
        order.setTotal(total);
        orderRepository.save(order);
        orderEventProducer.publishOrderCreated(order.getId(), userId, Map.of(
            "orderId", order.getId(), "userId", userId, "total", total, "status", "CREATED"
        ));
        return toResponse(order);
    }

    public OrderResponse getById(String orderId, String userId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (!order.getUserId().equals(userId))
            throw new IllegalArgumentException("Order not found");
        return toResponse(order);
    }

    public List<OrderResponse> getByUserId(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateStatus(String orderId, String userId, String newStatus) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (!order.getUserId().equals(userId))
            throw new IllegalArgumentException("Order not found");
        String transition = order.getStatus() + " -> " + newStatus;
        if (!VALID_TRANSITIONS.contains(transition))
            throw new IllegalArgumentException("Invalid status transition: " + transition);
        order.setStatus(newStatus);
        orderRepository.save(order);
        orderEventProducer.publishOrderUpdated(order.getId(), userId, Map.of(
            "orderId", order.getId(), "status", newStatus
        ));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancel(String orderId, String userId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (!order.getUserId().equals(userId))
            throw new IllegalArgumentException("Order not found");
        if (!"CREATED".equals(order.getStatus()))
            throw new IllegalStateException("Only CREATED orders can be cancelled");
        return updateStatus(orderId, userId, "CANCELLED");
    }

    private OrderResponse toResponse(OrderEntity order) {
        List<OrderResponse.OrderItemDto> items = order.getItems().stream()
                .map(i -> new OrderResponse.OrderItemDto(i.getProductId(), i.getQuantity(), i.getPrice()))
                .collect(Collectors.toList());
        return new OrderResponse(order.getId(), order.getUserId(), order.getStatus(), order.getTotal(), items);
    }
}
