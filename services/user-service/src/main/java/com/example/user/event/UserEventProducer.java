package com.example.user.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class UserEventProducer {

    private static final String TOPIC_USER_EVENTS = "user.events";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public UserEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishUserRegistered(String userId, String email) {
        publish("user.registered", userId, Map.of("userId", userId, "email", email));
    }

    public void publishUserUpdated(String userId, Object payload) {
        publish("user.updated", userId, payload);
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
            kafkaTemplate.send(TOPIC_USER_EVENTS, aggregateId, body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish user event", e);
        }
    }
}
