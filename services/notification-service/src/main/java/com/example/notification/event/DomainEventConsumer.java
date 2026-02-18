package com.example.notification.event;

import com.example.notification.entity.NotificationEntity;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.service.NotificationSender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class DomainEventConsumer {

    private final NotificationRepository notificationRepository;
    private final NotificationSender notificationSender;
    private final ObjectMapper objectMapper;

    public DomainEventConsumer(NotificationRepository notificationRepository,
                               NotificationSender notificationSender,
                               ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.notificationSender = notificationSender;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "order.events", groupId = "notification-service")
    @Transactional
    public void handleOrderEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.get("eventType").asText();
            String userId = node.has("userId") ? node.get("userId").asText() : "";
            String orderId = node.get("aggregateId").asText();
            if ("order.created".equals(eventType)) {
                saveAndSend(userId, "email", "Order created", "orderId=" + orderId, "Order " + orderId + " has been created.");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to process order event", e);
        }
    }

    @KafkaListener(topics = "payment.events", groupId = "notification-service")
    @Transactional
    public void handlePaymentEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.get("eventType").asText();
            String orderId = node.has("orderId") ? node.get("orderId").asText() : "";
            if ("payment.completed".equals(eventType)) {
                JsonNode payload = node.has("payload") ? node.get("payload") : node;
                String paymentId = payload.has("paymentId") ? payload.get("paymentId").asText() : node.get("aggregateId").asText();
                saveAndSend("", "email", "Payment completed", "paymentId=" + paymentId, "Payment for order " + orderId + " completed.");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to process payment event", e);
        }
    }

    @KafkaListener(topics = "user.events", groupId = "notification-service")
    @Transactional
    public void handleUserEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.get("eventType").asText();
            String userId = node.get("aggregateId").asText();
            JsonNode payload = node.has("payload") ? node.get("payload") : node;
            String email = payload.has("email") ? payload.get("email").asText() : "";
            if ("user.registered".equals(eventType)) {
                saveAndSend(userId, "email", "Welcome", "user.registered", "Welcome! Your account has been created.");
                notificationSender.sendEmail(email, "Welcome", "Your account has been created.");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to process user event", e);
        }
    }

    private void saveAndSend(String userId, String channel, String subject, String payload, String body) {
        NotificationEntity n = new NotificationEntity();
        n.setId(UUID.randomUUID().toString());
        n.setUserId(userId);
        n.setChannel(channel);
        n.setPayload(payload);
        n.setStatus("SENT");
        n.setSentAt(Instant.now());
        notificationRepository.save(n);
        if (channel.equals("email") && !userId.isBlank()) {
            notificationSender.sendEmail(userId, subject, body);
        }
    }
}
