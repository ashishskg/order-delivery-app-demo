package com.example.auth.repository;

import com.example.auth.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, String> {
    List<RefreshTokenEntity> findByUserId(String userId);
    java.util.Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);
    void deleteByExpiresAtBefore(Instant instant);
}
