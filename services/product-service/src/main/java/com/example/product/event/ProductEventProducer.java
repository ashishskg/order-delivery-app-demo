package com.example.product.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class ProductEventProducer {

    private static final String TOPIC = "product.events";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public ProductEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishProductUpdated(String productId, Object payload) {
        publish("product.updated", productId, payload);
    }

    public void publishStockReserved(String productId, int quantity) {
        publish("stock.reserved", productId, Map.of("productId", productId, "quantity", quantity));
    }

    private void publish(String eventType, String aggregateId, Object payload) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", eventType,
                "timestamp", System.currentTimeMillis(),
                "aggregateId", aggregateId,
                "payload", payload
            ));
            kafkaTemplate.send(TOPIC, aggregateId, body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish product event", e);
        }
    }
}
