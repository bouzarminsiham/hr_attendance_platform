package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PointageCalculServiceTest {

    private final PointageCalculService calcul = new PointageCalculService(15);

    private static final CreneauInfo MATIN = new CreneauInfo(1L, LocalTime.of(8, 0), LocalTime.of(12, 0));
    private static final CreneauInfo APRES_MIDI = new CreneauInfo(2L, LocalTime.of(14, 0), LocalTime.of(18, 0));
    private static final List<CreneauInfo> JOURNEE = List.of(MATIN, APRES_MIDI);

    private Pointage pointage(CreneauInfo c, String arrivee, String depart) {
        return Pointage.builder().employeId(7L).datePointage(LocalDate.of(2026, 12, 17))
                .creneauId(c.idCreneau()).creneauDebut(c.heureDebut()).creneauFin(c.heureFin())
                .heureArrivee(LocalTime.parse(arrivee)).heureDepart(depart == null ? null : LocalTime.parse(depart)).build();
    }

    @Test
    void creneauLePlusProche_choisitLeDebutLePlusProche() {
        assertThat(calcul.creneauLePlusProche(JOURNEE, LocalTime.of(13, 40))).isEqualTo(APRES_MIDI);
        assertThat(calcul.creneauLePlusProche(JOURNEE, LocalTime.of(8, 10))).isEqualTo(MATIN);
    }

    @Test
    void arrivee_alHeure_estPresent() {
        Pointage p = pointage(MATIN, "07:55", null);
        calcul.calculerArrivee(p, TypeJour.TRAVAILLE);
        assertThat(p.getStatus()).isEqualTo(StatusPointage.PRESENT);
        assertThat(p.getDureeRetard()).isEqualTo(Duration.ZERO);
    }

    @Test
    void arrivee_danslaTolerance_estRetard() {
        Pointage p = pointage(MATIN, "08:10", null);
        calcul.calculerArrivee(p, TypeJour.TRAVAILLE);
        assertThat(p.getStatus()).isEqualTo(StatusPointage.RETARD);
        assertThat(p.getDureeRetard()).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void arrivee_auDelaDeLaTolerance_estAnomalie() {
        Pointage p = pointage(MATIN, "08:40", null);
        calcul.calculerArrivee(p, TypeJour.TRAVAILLE);
        assertThat(p.getStatus()).isEqualTo(StatusPointage.ANOMALIE);
    }

    @Test
    void arrivee_unJourDeRepos_nAPasDeRetard() {
        Pointage p = pointage(MATIN, "10:00", null);
        calcul.calculerArrivee(p, TypeJour.REPOS);
        assertThat(p.getStatus()).isEqualTo(StatusPointage.PRESENT);
        assertThat(p.getDureeRetard()).isEqualTo(Duration.ZERO);
    }

    @Test
    void depart_pleinCreneau_neGenerePasDHeuresSup() {
        Pointage p = pointage(MATIN, "08:00", "12:00");
        calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE);
        assertThat(p.getDureeTravaillee()).isEqualTo(Duration.ofHours(4));
        assertThat(p.getDureeHeuresSup()).isEqualTo(Duration.ZERO);
        assertThat(p.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.NON_APPLICABLE);
    }

    @Test
    void depart_tardif_generesDesHeuresSupEnAttente() {
        Pointage p = pointage(APRES_MIDI, "14:00", "19:30");
        calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE);
        assertThat(p.getDureeHeuresSup()).isEqualTo(Duration.ofMinutes(90));
        assertThat(p.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.EN_ATTENTE);
    }

    @Test
    void travailPendantLaPause_compteEnHeuresSup() {
        // pas de départ à midi : 08:00-18:00, la pause 12:00-14:00 est du temps hors créneaux
        Pointage p = pointage(MATIN, "08:00", "18:00");
        calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE);
        assertThat(p.getDureeTravaillee()).isEqualTo(Duration.ofHours(10));
        assertThat(p.getDureeHeuresSup()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void jourDeRepos_toutLeTempsTravailleEstEnHeuresSup() {
        Pointage p = pointage(MATIN, "08:00", "12:00");
        calcul.calculerDepart(p, JOURNEE, TypeJour.REPOS);
        assertThat(p.getDureeHeuresSup()).isEqualTo(Duration.ofHours(4));
        assertThat(p.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.EN_ATTENTE);
    }

    @Test
    void departAvantLaFinDuCreneau_estAnomalie() {
        Pointage p = pointage(MATIN, "08:00", "11:00");
        calcul.calculerArrivee(p, TypeJour.TRAVAILLE);
        calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE);
        assertThat(p.getStatus()).isEqualTo(StatusPointage.ANOMALIE);
    }

    @Test
    void departAvantLArrivee_estRefuse() {
        Pointage p = pointage(MATIN, "12:00", "08:00");
        assertThatThrownBy(() -> calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void recalcul_reinitialiseLaDecisionSurLesHeuresSup() {
        Pointage p = pointage(APRES_MIDI, "14:00", "19:00");
        p.setStatutHeuresSup(StatutValidationHeuresSup.VALIDEE);
        p.setDureeHeuresSupMajoree(Duration.ofMinutes(75));

        calcul.calculerDepart(p, JOURNEE, TypeJour.TRAVAILLE);

        assertThat(p.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.EN_ATTENTE);
        assertThat(p.getDureeHeuresSupMajoree()).isNull();
    }
}
