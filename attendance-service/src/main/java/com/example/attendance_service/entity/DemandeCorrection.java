package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "demandes_correction")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DemandeCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCorrection;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    // manager direct au moment de la demande
    @Column
    private Long managerId;

    @Column(nullable = false)
    private LocalDate dateConcernee;

    @Column(name = "creneau_id", nullable = false)
    private Long creneauId;

    @Column(name = "heure_arrivee_proposee")
    private LocalTime heureArriveeProposee;

    @Column(name = "heure_depart_proposee")
    private LocalTime heureDepartProposee;

    @Column(nullable = false)
    private String motif;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StatutCorrection statut = StatutCorrection.EN_ATTENTE;

    @Column(name = "motif_refus")
    private String motifRefus;

    @Column(name = "date_creation", nullable = false)
    @Builder.Default
    private LocalDateTime dateCreation = LocalDateTime.now();
}
