package com.example.notification.service;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stub for email/push/SMS. In production, integrate with AWS SES, SNS, or similar.
 */
@Service
public class NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(NotificationSender.class);

    public void sendEmail(String to, String subject, String body) {
        log.info("NOTIFICATION email to={} subject={} body={}", to, subject, body);
        // AWS SES: amazonSES.sendEmail(...)
    }

    public void sendPush(String userId, String title, String body) {
        log.info("NOTIFICATION push userId={} title={} body={}", userId, title, body);
    }

    public void sendSms(String phone, String message) {
        log.info("NOTIFICATION sms to={} message={}", phone, message);
    }
}
