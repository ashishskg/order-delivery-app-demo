package com.example.payment.event;

import com.example.payment.service.PaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public OrderEventConsumer(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "order.events", groupId = "payment-service")
    public void handle(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.get("eventType").asText();
            if ("order.created".equals(eventType)) {
                String orderId = node.get("aggregateId").asText();
                JsonNode payload = node.has("payload") ? node.get("payload") : node;
                String userId = node.has("userId") ? node.get("userId").asText() : (payload.has("userId") ? payload.get("userId").asText() : "");
                java.math.BigDecimal total = payload.has("total") ? payload.get("total").decimalValue() : java.math.BigDecimal.ZERO;
                paymentService.initiatePaymentForOrder(orderId, userId, total);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to process order event", e);
        }
    }
}
