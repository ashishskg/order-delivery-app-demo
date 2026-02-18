package com.example.payment.service;

import com.example.payment.entity.PaymentEntity;
import com.example.payment.event.PaymentEventProducer;
import com.example.payment.repository.PaymentRepository;
import com.example.payment.web.dto.PaymentRequest;
import com.example.payment.web.dto.PaymentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer paymentEventProducer;

    public PaymentService(PaymentRepository paymentRepository, PaymentEventProducer paymentEventProducer) {
        this.paymentRepository = paymentRepository;
        this.paymentEventProducer = paymentEventProducer;
    }

    @Transactional
    public PaymentResponse create(String userId, PaymentRequest request, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            paymentRepository.findByIdempotencyKey(idempotencyKey).ifPresent(p -> {
                throw new IdempotentResponse(PaymentResponse.from(p));
            });
        }
        PaymentEntity p = new PaymentEntity();
        p.setId(UUID.randomUUID().toString());
        p.setOrderId(request.orderId());
        p.setAmount(request.amount());
        p.setStatus("PENDING");
        p.setIdempotencyKey(idempotencyKey);
        paymentRepository.save(p);
        return PaymentResponse.from(p);
    }

    @Transactional
    public void initiatePaymentForOrder(String orderId, String userId, BigDecimal total) {
        if (paymentRepository.findByOrderId(orderId).isPresent()) return;
        PaymentEntity p = new PaymentEntity();
        p.setId(UUID.randomUUID().toString());
        p.setOrderId(orderId);
        p.setAmount(total);
        p.setStatus("PENDING");
        paymentRepository.save(p);
    }

    @Transactional
    public PaymentResponse complete(String paymentId, String externalId) {
        PaymentEntity p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        p.setStatus("COMPLETED");
        p.setExternalId(externalId);
        paymentRepository.save(p);
        paymentEventProducer.publishPaymentCompleted(paymentId, p.getOrderId(), Map.of(
            "paymentId", paymentId, "orderId", p.getOrderId(), "amount", p.getAmount()
        ));
        return PaymentResponse.from(p);
    }

    @Transactional
    public PaymentResponse fail(String paymentId, String reason) {
        PaymentEntity p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        p.setStatus("FAILED");
        paymentRepository.save(p);
        paymentEventProducer.publishPaymentFailed(paymentId, p.getOrderId(), Map.of("reason", reason));
        return PaymentResponse.from(p);
    }

    public PaymentResponse getById(String paymentId) {
        PaymentEntity p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        return PaymentResponse.from(p);
    }

    public static class IdempotentResponse extends RuntimeException {
        private final PaymentResponse response;
        IdempotentResponse(PaymentResponse response) { this.response = response; }
        public PaymentResponse getResponse() { return response; }
    }
}
