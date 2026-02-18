package com.example.order.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class OrderEventProducer {

    private static final String TOPIC = "order.events";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public OrderEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishOrderCreated(String orderId, String userId, Object payload) {
        publish("order.created", orderId, userId, payload);
    }

    public void publishOrderUpdated(String orderId, String userId, Object payload) {
        publish("order.updated", orderId, userId, payload);
    }

    private void publish(String eventType, String orderId, String userId, Object payload) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", eventType,
                "timestamp", System.currentTimeMillis(),
                "aggregateId", orderId,
                "userId", userId,
                "payload", payload
            ));
            kafkaTemplate.send(TOPIC, orderId, body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish order event", e);
        }
    }
}
