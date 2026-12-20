package com.example.attendance_service.scheduler;

import com.example.attendance_service.repository.SessionQrRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class SessionQrScheduler {

    private final SessionQrRepository sessionQrRepository;
    private final Clock clock;

    /** Toutes les minutes : supprime les jetons QR expirés depuis plus d'une minute. */
    @Scheduled(fixedDelay = 60_000)
    public void purgerJetonsExpires() {
        int n = sessionQrRepository.purgerExpires(LocalDateTime.now(clock).minusMinutes(1));
        if (n > 0) {
            log.debug("{} jeton(s) QR expiré(s) supprimé(s)", n);
        }
    }
}
