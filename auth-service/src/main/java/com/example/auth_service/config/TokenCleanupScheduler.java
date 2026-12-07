package com.example.auth_service.config;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.example.auth_service.repository.RevokedTokenRepository;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final RevokedTokenRepository revokedTokenRepository;

    @Scheduled(cron = "0 0 3 * * *") // tous les jours à 3h du matin
    public void purgeExpiredRevokedTokens() {
        revokedTokenRepository.deleteAllExpiredBefore(LocalDateTime.now());
    }
}