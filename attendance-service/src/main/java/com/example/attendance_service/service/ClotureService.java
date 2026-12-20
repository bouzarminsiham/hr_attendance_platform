package com.example.attendance_service.service;

import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.dto.response.CumulMensuelResponseDTO;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.ConflictException;
import com.example.attendance_service.repository.AbsenceValideeRepository;
import com.example.attendance_service.repository.JourClotureRepository;
import com.example.attendance_service.repository.PointageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Statut définitif d'un jour pour un employé, calculé à partir des pointages, des absences validées
 * (copie locale) et de la nature du jour (travaillé, repos, férié).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ClotureService {

    private final PointageRepository pointageRepository;
    private final AbsenceValideeRepository absenceRepository;
    private final JourClotureRepository jourClotureRepository;
    private final EmployeServiceClient employeClient;
    private final TypeJourService typeJourService;
    private final Clock clock;

    // Injection par champ (hors constructeur) : même tolérance que PointageCalculService
    @Value("${attendance.retard.seuil-minutes:15}")
    private int seuilRetardMinutes = 15;

    public JourCloture calculerEtEnregistrer(Long employeId, LocalDate date) {
        return calculerJour(employeClient.getEmploye(employeId), date);
    }

    public JourCloture calculerJour(EmployeInterne employe, LocalDate date) {
        ProfilInfo profil = employe.profil();
        if (profil == null) {
            throw new ConflictException("Aucun profil horaire n'est affecté à l'employé " + employe.idEmploye());
        }
        Long employeId = employe.idEmploye();
        List<Pointage> pointages = pointageRepository.findByEmployeIdAndDatePointage(employeId, date);
        Optional<AbsenceValidee> absence = absenceRepository.findActivesADate(employeId, date).stream().findFirst();
        TypeJour type = typeJourService.categorie(profil, date);

        JourCloture jour = jourClotureRepository.findByEmployeIdAndDateJour(employeId, date)
                .orElse(JourCloture.builder().employeId(employeId).dateJour(date).build());

        if (type == TypeJour.TRAVAILLE && absence.isPresent()) {
            appliquerAbsence(jour, absence.get(), profil);
        } else if (!pointages.isEmpty()) {
            appliquerPointage(jour, pointages);
        } else if (type == TypeJour.FERIE) {
            appliquerNeutre(jour, StatutJour.FERIE);
        } else if (type == TypeJour.REPOS) {
            appliquerNeutre(jour, StatutJour.REPOS);
        } else {
            appliquerAnomalie(jour);
        }
        jour.setDateCalcul(LocalDateTime.now(clock));
        return jourClotureRepository.save(jour);
    }

    /** Recalcule une plage de jours passés (absence validée ou annulée après coup). Les jours à venir sont ignorés. */
    public void recalculerPeriode(Long employeId, LocalDate debut, LocalDate fin) {
        LocalDate hier = LocalDate.now(clock).minusDays(1);
        LocalDate borneFin = fin.isAfter(hier) ? hier : fin;
        if (borneFin.isBefore(debut)) {
            return;
        }
        EmployeInterne employe = employeClient.getEmploye(employeId);
        for (LocalDate jour = debut; !jour.isAfter(borneFin); jour = jour.plusDays(1)) {
            calculerJour(employe, jour);
        }
    }

    private void appliquerAbsence(JourCloture jour, AbsenceValidee absence, ProfilInfo profil) {
        jour.setDemandeAbsenceId(absence.getDemandeId());
        jour.setPointageId(null);
        jour.setMotifAnomalie(null);
        jour.setDureeHeuresSup(Duration.ZERO);
        jour.setDureeHeuresSupEnAttente(Duration.ZERO);
        jour.setDureeManquante(Duration.ZERO);
        if (absence.isValorisee()) {
            jour.setStatut(StatutJour.ABSENCE_VALORISEE);
            jour.setDureeTravaillee(profil.dureeAttendue());
        } else {
            jour.setStatut(StatutJour.ABSENCE_NON_VALORISEE);
            jour.setDureeTravaillee(Duration.ZERO);
        }
    }

    private void appliquerPointage(JourCloture jour, List<Pointage> pointages) {
        jour.setDemandeAbsenceId(null);
        jour.setPointageId(pointages.get(0).getIdPointage()); // référence, pas exhaustif si plusieurs

        Duration totalTravaille = Duration.ZERO;
        Duration totalRetard = Duration.ZERO;
        Duration totalHeuresSup = Duration.ZERO;
        Duration totalHeuresSupEnAttente = Duration.ZERO;
        StatutJour pire = StatutJour.PRESENT;
        MotifAnomalie motif = null;

        for (Pointage p : pointages) {
            totalTravaille = totalTravaille.plus(nz(p.getDureeTravaillee()));
            totalRetard = totalRetard.plus(nz(p.getDureeRetard()));
            if (p.getStatutHeuresSup() == StatutValidationHeuresSup.VALIDEE) {
                totalHeuresSup = totalHeuresSup.plus(nz(p.getDureeHeuresSupMajoree()));
            } else if (p.getStatutHeuresSup() == StatutValidationHeuresSup.EN_ATTENTE) {
                totalHeuresSupEnAttente = totalHeuresSupEnAttente.plus(nz(p.getDureeHeuresSup()));
            }
            StatutJour statut = p.getHeureDepart() == null ? StatutJour.IRREGULIER
                    : p.getStatus() == StatusPointage.ANOMALIE ? StatutJour.ANOMALIE
                    : p.getStatus() == StatusPointage.RETARD ? StatutJour.RETARD
                    : StatutJour.PRESENT;
            if (gravite(statut) > gravite(pire)) {
                pire = statut;
                motif = motifDe(p);
            }
        }
        jour.setMotifAnomalie(motif);
        jour.setDureeTravaillee(totalTravaille);
        jour.setDureeManquante(totalRetard);
        jour.setDureeHeuresSup(totalHeuresSup);
        jour.setDureeHeuresSupEnAttente(totalHeuresSupEnAttente);
        jour.setStatut(pire);
    }

    private void appliquerNeutre(JourCloture jour, StatutJour statut) {
        jour.setPointageId(null);
        jour.setDemandeAbsenceId(null);
        jour.setMotifAnomalie(null);
        jour.setStatut(statut);
        jour.setDureeTravaillee(Duration.ZERO);
        jour.setDureeHeuresSup(Duration.ZERO);
        jour.setDureeHeuresSupEnAttente(Duration.ZERO);
        jour.setDureeManquante(Duration.ZERO);
    }

    private void appliquerAnomalie(JourCloture jour) {
        appliquerNeutre(jour, StatutJour.ANOMALIE);
        jour.setMotifAnomalie(MotifAnomalie.AUCUN_POINTAGE);
        jour.setDureeManquante(null);
    }

    /** Cause du statut IRREGULIER / ANOMALIE d'un pointage (null pour PRESENT et RETARD). */
    private MotifAnomalie motifDe(Pointage p) {
        if (p.getHeureDepart() == null) {
            return MotifAnomalie.SORTIE_MANQUANTE;
        }
        if (p.getStatus() != StatusPointage.ANOMALIE) {
            return null;
        }
        boolean retardExcessif = p.getDureeRetard() != null && p.getDureeRetard().toMinutes() > seuilRetardMinutes;
        if (retardExcessif) {
            return MotifAnomalie.RETARD_EXCESSIF;
        }
        boolean departAnticipe = p.getCreneauFin() != null && p.getHeureDepart().isBefore(p.getCreneauFin());
        return departAnticipe ? MotifAnomalie.DEPART_ANTICIPE : null;
    }

    private int gravite(StatutJour s) {
        return switch (s) {
            case PRESENT -> 0;
            case RETARD -> 1;
            case IRREGULIER, ANOMALIE -> 2;
            default -> 0;
        };
    }

    private Duration nz(Duration d) {
        return d != null ? d : Duration.ZERO;
    }

    @Transactional(readOnly = true)
    public CumulMensuelResponseDTO calculerCumul(Long employeId, int annee, int mois) {
        LocalDate debutMois = LocalDate.of(annee, mois, 1);
        LocalDate finMois = debutMois.withDayOfMonth(debutMois.lengthOfMonth());
        LocalDate hier = LocalDate.now(clock).minusDays(1);
        LocalDate borneFin = finMois.isAfter(hier) ? hier : finMois;

        CumulMensuelResponseDTO dto = new CumulMensuelResponseDTO();
        dto.setEmployeId(employeId);
        dto.setAnnee(annee);
        dto.setMois(mois);
        Duration travaille = Duration.ZERO;
        Duration heuresSup = Duration.ZERO;
        Duration manquant = Duration.ZERO;
        Duration enAttente = Duration.ZERO;
        Map<StatutJour, Long> compteurs = new EnumMap<>(StatutJour.class);

        if (!borneFin.isBefore(debutMois)) {
            for (JourCloture j : jourClotureRepository.findByEmployeIdAndDateJourBetween(employeId, debutMois, borneFin)) {
                travaille = travaille.plus(nz(j.getDureeTravaillee()));
                heuresSup = heuresSup.plus(nz(j.getDureeHeuresSup()));
                manquant = manquant.plus(nz(j.getDureeManquante()));
                enAttente = enAttente.plus(nz(j.getDureeHeuresSupEnAttente()));
                compteurs.merge(j.getStatut(), 1L, Long::sum);
            }
        }
        dto.setDureeTravailleeTotal(travaille);
        dto.setDureeHeuresSupTotal(heuresSup);
        dto.setDureeManquanteTotal(manquant);
        dto.setDureeHeuresSupEnAttenteTotale(enAttente);
        dto.setNombreJoursParStatut(compteurs);
        return dto;
    }
}
