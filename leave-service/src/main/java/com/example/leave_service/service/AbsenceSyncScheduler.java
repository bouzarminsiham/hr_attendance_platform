package com.example.leave_service.service;

import com.example.leave_service.repository.DemandeAbsenceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/** Reprise : réessaie régulièrement les transmissions au pointage qui ont échoué. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AbsenceSyncScheduler {

    private final DemandeAbsenceRepository repository;
    private final AbsenceSyncService syncService;

    @Value("${leave.sync.max-tentatives:50}")
    private int maxTentatives;

    @Scheduled(fixedDelayString = "${leave.sync.interval-ms:60000}")
    public void reprendre() {
        List<Long> ids = repository.findIdsASynchroniser(maxTentatives);
        if (!ids.isEmpty()) {
            log.info("Reprise de la transmission de {} demande(s) au pointage", ids.size());
        }
        ids.forEach(syncService::synchroniser);
    }
}
