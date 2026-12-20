package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/** Une session de présence (arrivée + départ) rattachée à un créneau du profil de l'employé. */
@Entity
@Table(name = "pointages", uniqueConstraints = @UniqueConstraint(columnNames = {"employe_id", "date_pointage", "creneau_id"}))
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Pointage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPointage;

    @Column(nullable = false)
    private Long employeId;

    // manager direct au moment du pointage : décide des heures supplémentaires
    @Column
    private Long managerId;

    @Column(name = "date_pointage", nullable = false)
    private LocalDate datePointage;

    // créneau d'employee-service : référence + copie des horaires (le profil peut changer après coup)
    @Column(name = "creneau_id", nullable = false)
    private Long creneauId;

    @Column(nullable = false)
    private LocalTime creneauDebut;

    @Column(nullable = false)
    private LocalTime creneauFin;

    @Column
    private LocalTime heureArrivee;

    @Column
    private LocalTime heureDepart;

    @Column(name = "duree_retard")
    private Duration dureeRetard;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StatusPointage status = StatusPointage.ABSENT;

    @Column(name = "duree_travaillee")
    private Duration dureeTravaillee;

    @Column(name = "duree_heures_sup")
    private Duration dureeHeuresSup;

    @Column(name = "statut_heures_sup", nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StatutValidationHeuresSup statutHeuresSup = StatutValidationHeuresSup.NON_APPLICABLE;

    @Column(name = "duree_heures_sup_majoree")
    private Duration dureeHeuresSupMajoree;

    @Column
    private String motifRefusHeuresSup;
}
