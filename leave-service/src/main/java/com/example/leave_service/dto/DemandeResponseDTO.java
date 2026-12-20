package com.example.leave_service.dto;

import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.entity.TypeAbsence;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class DemandeResponseDTO {
    private Long idDemande;
    private Long employeId;
    private Long managerId;
    private TypeAbsence type;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String motif;
    private StatutDemande statut;
    private String motifDecision;
    private LocalDateTime dateCreation;
    private LocalDateTime valideeLe;
    // false : la validation (ou l'annulation) n'a pas encore été transmise au service de pointage
    private boolean pointageAJour;
}
