package com.example.leave_service.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Premier essai immédiat, en arrière-plan, une fois la décision enregistrée en base. */
@Component
@RequiredArgsConstructor
public class AbsenceSyncListener {

    private final AbsenceSyncService syncService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void apresValidation(AbsenceAChangerEvent event) {
        syncService.synchroniser(event.idDemande());
    }
}
