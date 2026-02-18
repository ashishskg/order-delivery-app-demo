package com.example.payment.web;

import com.example.payment.service.PaymentService;
import com.example.payment.web.dto.PaymentRequest;
import com.example.payment.web.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PaymentRequest request) {
        try {
            return ResponseEntity.ok(paymentService.create(userId, request, idempotencyKey));
        } catch (PaymentService.IdempotentResponse e) {
            return ResponseEntity.ok(e.getResponse());
        }
    }

    @PostMapping("/{paymentId}/complete")
    public ResponseEntity<PaymentResponse> complete(
            @PathVariable String paymentId,
            @RequestParam(required = false) String externalId) {
        return ResponseEntity.ok(paymentService.complete(paymentId, externalId != null ? externalId : "webhook-" + paymentId));
    }

    @PostMapping("/{paymentId}/fail")
    public ResponseEntity<PaymentResponse> fail(
            @PathVariable String paymentId,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(paymentService.fail(paymentId, reason != null ? reason : "Unknown"));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getById(@PathVariable String paymentId) {
        return ResponseEntity.ok(paymentService.getById(paymentId));
    }
}
