package com.example.attendance_service.scheduler;

import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.service.ClotureService;
import com.example.attendance_service.service.CorrectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClotureScheduler {

    private final EmployeServiceClient employeClient;
    private final ClotureService clotureService;
    private final CorrectionService correctionService;
    private final Clock clock;

    /** Clôture de la veille pour tous les employés actifs (heure locale de l'entreprise). */
    @Scheduled(cron = "0 30 0 * * *", zone = "${attendance.timezone:Africa/Casablanca}")
    public void cloturerJourneeVeille() {
        LocalDate hier = LocalDate.now(clock).minusDays(1);
        List<Long> employes;
        try {
            employes = employeClient.listerActifs();
        } catch (RuntimeException e) {
            log.error("Clôture du {} impossible : liste des employés indisponible", hier, e);
            return;
        }
        int echecs = 0;
        for (Long employeId : employes) {
            try {
                clotureService.calculerEtEnregistrer(employeId, hier);
            } catch (Exception e) {
                echecs++;
                log.error("Échec de clôture pour l'employé {} au {}", employeId, hier, e);
            }
        }
        log.info("Clôture du {} terminée : {} employé(s), {} échec(s)", hier, employes.size(), echecs);
    }

    /** Le 1er du mois : les corrections encore en attente sur le mois écoulé expirent. */
    @Scheduled(cron = "0 5 0 * * *", zone = "${attendance.timezone:Africa/Casablanca}")
    public void expirerCorrections() {
        int n = correctionService.expirerCorrectionsVerrouillees();
        if (n > 0) {
            log.info("{} demande(s) de correction expirée(s) (mois verrouillé)", n);
        }
    }
}
