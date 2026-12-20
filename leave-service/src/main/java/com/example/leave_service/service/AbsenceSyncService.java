package com.example.leave_service.service;

import com.example.leave_service.client.AttendanceClient;
import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.repository.DemandeAbsenceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transmet au pointage une validation ou une annulation. Idempotent : peut être rejoué sans risque. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbsenceSyncService {

    private final DemandeAbsenceRepository repository;
    private final AttendanceClient attendanceClient;

    @Transactional
    public void synchroniser(Long idDemande) {
        DemandeAbsence d = repository.findById(idDemande).orElse(null);
        if (d == null || d.isPointageAJour()) {
            return;
        }
        try {
            if (d.getStatut() == StatutDemande.VALIDEE) {
                attendanceClient.publier(d);
            } else if (d.getStatut() == StatutDemande.ANNULEE && d.getValideeLe() != null) {
                attendanceClient.annuler(d.getIdDemande());
            }
            d.setPointageAJour(true);
            d.setDerniereErreurSync(null);
        } catch (RuntimeException e) {
            d.setTentativesSync(d.getTentativesSync() + 1);
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            d.setDerniereErreurSync(message.length() > 250 ? message.substring(0, 250) : message);
            log.warn("Transmission de la demande {} au pointage échouée (tentative {}) : {}",
                    idDemande, d.getTentativesSync(), message);
        }
    }
}
