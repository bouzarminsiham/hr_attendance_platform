package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.BadRequestException;
import com.example.attendance_service.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/**
 * Calculs d'un pointage (sans accès base).
 * Heures supplémentaires = temps travaillé hors des créneaux du profil (pause comprise) ;
 * un jour de repos ou férié, tout le temps travaillé est en heures supplémentaires.
 */
@Component
public class PointageCalculService {

    private final int seuilRetardMinutes;

    public PointageCalculService(@Value("${attendance.retard.seuil-minutes:15}") int seuilRetardMinutes) {
        this.seuilRetardMinutes = seuilRetardMinutes;
    }

    /** Créneau dont le début est le plus proche de l'heure donnée, parmi les créneaux candidats. */
    public CreneauInfo creneauLePlusProche(List<CreneauInfo> candidats, LocalTime maintenant) {
        return candidats.stream()
                .min(Comparator.comparingLong(c -> Math.abs(Duration.between(c.heureDebut(), maintenant).toMinutes())))
                .orElseThrow(() -> new ConflictException("Aucun créneau disponible pour ce pointage"));
    }

    public void calculerArrivee(Pointage p, TypeJour type) {
        if (type != TypeJour.TRAVAILLE) {
            p.setDureeRetard(Duration.ZERO);
            p.setStatus(StatusPointage.PRESENT);
            return;
        }
        Duration ecart = Duration.between(p.getCreneauDebut(), p.getHeureArrivee());
        if (ecart.isNegative() || ecart.isZero()) {
            p.setDureeRetard(Duration.ZERO);
            p.setStatus(StatusPointage.PRESENT);
        } else if (ecart.toMinutes() <= seuilRetardMinutes) {
            p.setDureeRetard(ecart);
            p.setStatus(StatusPointage.RETARD);
        } else {
            p.setDureeRetard(ecart);
            p.setStatus(StatusPointage.ANOMALIE);
        }
    }

    public void calculerDepart(Pointage p, List<CreneauInfo> creneauxDuProfil, TypeJour type) {
        Duration travaille = Duration.between(p.getHeureArrivee(), p.getHeureDepart());
        if (travaille.isNegative()) {
            throw new BadRequestException("L'heure de départ précède l'heure d'arrivée");
        }
        p.setDureeTravaillee(travaille);

        Duration heuresSup = travaille;
        if (type == TypeJour.TRAVAILLE) {
            for (CreneauInfo c : creneauxDuProfil) {
                heuresSup = heuresSup.minus(chevauchement(p.getHeureArrivee(), p.getHeureDepart(), c));
            }
            if (heuresSup.isNegative()) {
                heuresSup = Duration.ZERO;
            }
        }
        p.setDureeHeuresSup(heuresSup);
        p.setDureeHeuresSupMajoree(null);   // un nouveau calcul demande une nouvelle décision
        p.setMotifRefusHeuresSup(null);
        p.setStatutHeuresSup(heuresSup.isZero() ? StatutValidationHeuresSup.NON_APPLICABLE
                : StatutValidationHeuresSup.EN_ATTENTE);

        if (type == TypeJour.TRAVAILLE && p.getHeureDepart().isBefore(p.getCreneauFin())) {
            eleverStatutSiPlusGrave(p, StatusPointage.ANOMALIE); // départ avant la fin du créneau
        }
    }

    public void eleverStatutSiPlusGrave(Pointage p, StatusPointage nouveau) {
        if (gravite(nouveau) > gravite(p.getStatus())) {
            p.setStatus(nouveau);
        }
    }

    private Duration chevauchement(LocalTime arrivee, LocalTime depart, CreneauInfo c) {
        LocalTime debut = arrivee.isAfter(c.heureDebut()) ? arrivee : c.heureDebut();
        LocalTime fin = depart.isBefore(c.heureFin()) ? depart : c.heureFin();
        return fin.isAfter(debut) ? Duration.between(debut, fin) : Duration.ZERO;
    }

    private int gravite(StatusPointage s) {
        return switch (s) {
            case PRESENT -> 0;
            case RETARD -> 1;
            case ANOMALIE -> 2;
            case ABSENT -> 3;
        };
    }
}
