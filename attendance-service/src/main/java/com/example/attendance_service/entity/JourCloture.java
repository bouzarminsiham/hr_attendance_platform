package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "jours_cloture", uniqueConstraints = @UniqueConstraint(columnNames = {"employe_id", "date_jour"}))
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class JourCloture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idJourCloture;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    @Column(name = "date_jour", nullable = false)
    private LocalDate dateJour;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatutJour statut;

    @Column(name = "duree_travaillee")
    private Duration dureeTravaillee;

    @Column(name = "duree_heures_sup")
    private Duration dureeHeuresSup;

    @Column(name = "duree_manquante")
    private Duration dureeManquante;

    @Column(name = "duree_heures_sup_en_attente")
    private Duration dureeHeuresSupEnAttente;

    // Renseigné seulement pour les statuts ANOMALIE et IRREGULIER
    @Enumerated(EnumType.STRING)
    @Column(name = "motif_anomalie")
    private MotifAnomalie motifAnomalie;

    @Column(name = "pointage_id")
    private Long pointageId;

    // id de la demande dans leave-service
    @Column(name = "demande_absence_id")
    private Long demandeAbsenceId;

    @Column(name = "date_calcul", nullable = false)
    private LocalDateTime dateCalcul;
}
