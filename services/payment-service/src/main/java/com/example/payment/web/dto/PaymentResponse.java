package com.example.payment.web.dto;

import com.example.payment.entity.PaymentEntity;
import java.math.BigDecimal;

public record PaymentResponse(
    String id,
    String orderId,
    BigDecimal amount,
    String status,
    String externalId
) {
    public static PaymentResponse from(PaymentEntity p) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getAmount(), p.getStatus(), p.getExternalId());
    }
}
