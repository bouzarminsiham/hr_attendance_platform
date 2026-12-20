package com.example.attendance_service.dto.response;

import com.example.attendance_service.entity.StatutCorrection;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
public class DemandeCorrectionResponseDTO {
    private Long idCorrection;
    private Long employeId;
    private Long managerId;
    private LocalDate dateConcernee;
    private Long creneauId;
    private LocalTime heureArriveeProposee;
    private LocalTime heureDepartProposee;
    private String motif;
    private StatutCorrection statut;
    private String motifRefus;
    private LocalDateTime dateCreation;
}
