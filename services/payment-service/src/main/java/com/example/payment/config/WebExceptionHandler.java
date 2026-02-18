package com.example.payment.config;

import com.example.payment.service.PaymentService;
import com.example.payment.web.dto.PaymentResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class WebExceptionHandler {

    @ExceptionHandler(PaymentService.IdempotentResponse.class)
    public ResponseEntity<PaymentResponse> handleIdempotent(PaymentService.IdempotentResponse e) {
        return ResponseEntity.ok(e.getResponse());
    }
}
