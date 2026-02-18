package com.example.auth.service;

import com.example.auth.entity.RefreshTokenEntity;
import com.example.auth.entity.UserEntity;
import com.example.auth.repository.RefreshTokenRepository;
import com.example.auth.repository.UserRepository;
import com.example.auth.web.dto.LoginRequest;
import com.example.auth.web.dto.LoginResponse;
import com.example.auth.web.dto.RegisterRequest;
import com.example.auth.web.dto.RefreshRequest;
import com.example.auth.event.UserRegisteredProducer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRegisteredProducer userRegisteredProducer;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       JwtService jwtService, PasswordEncoder passwordEncoder,
                       UserRegisteredProducer userRegisteredProducer) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRegisteredProducer = userRegisteredProducer;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash()))
            throw new IllegalArgumentException("Invalid credentials");
        List<String> roles = Arrays.asList(user.getRoles().split(","));
        String accessToken = jwtService.createAccessToken(user.getId(), user.getEmail(), roles);
        String refreshTokenValue = jwtService.createRefreshToken();
        Instant expiresAt = Instant.now().plusSeconds(7 * 86400);
        RefreshTokenEntity rt = new RefreshTokenEntity();
        rt.setId(UUID.randomUUID().toString());
        rt.setUserId(user.getId());
        rt.setTokenHash(String.valueOf(refreshTokenValue.hashCode()));
        rt.setExpiresAt(expiresAt);
        refreshTokenRepository.save(rt);
        return new LoginResponse(user.getId(), accessToken, refreshTokenValue, "Bearer", (int) (7 * 86400));
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent())
            throw new IllegalArgumentException("Email already registered");
        UserEntity user = new UserEntity();
        user.setId(UUID.randomUUID().toString());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles("USER");
        userRepository.save(user);
        userRegisteredProducer.publishUserRegistered(user.getId(), user.getEmail());
        return login(new LoginRequest(request.email(), request.password()));
    }

    @Transactional
    public LoginResponse refresh(RefreshRequest request) {
        String tokenHash = String.valueOf(request.refreshToken().hashCode()); // simplified; use proper hash in prod
        RefreshTokenEntity rt = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        if (rt.getExpiresAt().isBefore(Instant.now()))
            throw new IllegalArgumentException("Refresh token expired");
        UserEntity user = userRepository.findById(rt.getUserId()).orElseThrow(() -> new IllegalArgumentException("User not found"));
        refreshTokenRepository.delete(rt);
        List<String> roles = Arrays.asList(user.getRoles().split(","));
        String newAccess = jwtService.createAccessToken(user.getId(), user.getEmail(), roles);
        String newRefreshValue = jwtService.createRefreshToken();
        RefreshTokenEntity newRt = new RefreshTokenEntity();
        newRt.setId(UUID.randomUUID().toString());
        newRt.setUserId(user.getId());
        newRt.setTokenHash(String.valueOf(newRefreshValue.hashCode()));
        newRt.setExpiresAt(Instant.now().plusSeconds(7 * 86400));
        refreshTokenRepository.save(newRt);
        return new LoginResponse(user.getId(), newAccess, newRefreshValue, "Bearer", (int) (7 * 86400));
    }
}
