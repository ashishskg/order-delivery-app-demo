package com.example.auth.web.dto;

public record LoginResponse(
    String userId,
    String accessToken,
    String refreshToken,
    String tokenType,
    int expiresIn
) {}
