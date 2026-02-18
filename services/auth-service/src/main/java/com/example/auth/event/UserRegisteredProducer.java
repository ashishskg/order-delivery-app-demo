package com.example.auth.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class UserRegisteredProducer {

    private static final String TOPIC = "user.events";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public UserRegisteredProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishUserRegistered(String userId, String email) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", "user.registered",
                "timestamp", System.currentTimeMillis(),
                "aggregateId", userId,
                "payload", Map.of("userId", userId, "email", email)
            ));
            kafkaTemplate.send(TOPIC, userId, body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish user.registered", e);
        }
    }
}
