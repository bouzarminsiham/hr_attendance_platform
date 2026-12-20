package com.example.leave_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "demandes_absence")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DemandeAbsence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDemande;

    @Column(nullable = false)
    private Long employeId;

    // manager direct au moment de la demande ; null = pas de manager, la demande va directement au RH
    @Column
    private Long managerId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TypeAbsence type;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    @Column(nullable = false)
    private String motif;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatutDemande statut;

    // motif du refus ou de l'annulation
    @Column
    private String motifDecision;

    // userId de la dernière personne ayant décidé
    @Column
    private Long decidePar;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column
    private LocalDateTime valideeLe;

    // false tant qu'attendance-service n'a pas été informé d'une validation ou d'une annulation
    @Column(name = "pointage_a_jour", nullable = false)
    @Builder.Default
    private boolean pointageAJour = true;

    @Column(nullable = false)
    private int tentativesSync;

    @Column
    private String derniereErreurSync;
}
