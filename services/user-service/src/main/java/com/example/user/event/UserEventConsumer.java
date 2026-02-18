package com.example.user.event;

import com.example.user.service.ProfileService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserEventConsumer {

    private final ProfileService profileService;
    private final ObjectMapper objectMapper;

    public UserEventConsumer(ProfileService profileService, ObjectMapper objectMapper) {
        this.profileService = profileService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "user.events", groupId = "user-service")
    public void handle(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.get("eventType").asText();
            String aggregateId = node.get("aggregateId").asText();
            if ("user.registered".equals(eventType)) {
                JsonNode payload = node.get("payload");
                String email = payload.has("email") ? payload.get("email").asText() : "";
                profileService.createProfileOnRegistration(aggregateId, email);
            }
        } catch (Exception e) {
            // Log and optionally send to DLQ
            throw new RuntimeException("Failed to process user event", e);
        }
    }
}
