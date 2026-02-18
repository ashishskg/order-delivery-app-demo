package com.example.payment.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class PaymentEventProducer {

    private static final String TOPIC = "payment.events";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PaymentEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishPaymentCompleted(String paymentId, String orderId, Object payload) {
        publish("payment.completed", paymentId, orderId, payload);
    }

    public void publishPaymentFailed(String paymentId, String orderId, Object payload) {
        publish("payment.failed", paymentId, orderId, payload);
    }

    private void publish(String eventType, String paymentId, String orderId, Object payload) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", eventType,
                "timestamp", System.currentTimeMillis(),
                "aggregateId", paymentId,
                "orderId", orderId,
                "payload", payload
            ));
            kafkaTemplate.send(TOPIC, paymentId, body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish payment event", e);
        }
    }
}
