package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Copie locale d'une absence validée dans leave-service. Le calcul de clôture ne dépend ainsi jamais
 * de la disponibilité de leave-service. L'id est celui de la demande dans leave-service.
 */
@Entity
@Table(name = "absences_validees")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AbsenceValidee {

    @Id
    private Long demandeId;

    @Column(nullable = false)
    private Long employeId;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    @Column(nullable = false)
    private String type;

    // une absence valorisée compte comme du temps travaillé
    @Column(nullable = false)
    private boolean valorisee;

    @Column(nullable = false)
    private boolean annulee;

    @Column(nullable = false)
    private LocalDateTime dateMaj;
}
