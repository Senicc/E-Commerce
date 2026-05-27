package com.ecommerce.ecommercebackend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final AuthService authService;

    // Nettoyage automatique chaque nuit à 2h00
    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupExpiredTokens() {
        log.info("Démarrage du nettoyage des refresh tokens expirés...");
        authService.cleanupExpiredTokens();
        log.info("Nettoyage terminé.");
    }
}