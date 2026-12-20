package com.example.attendance_service.dto;

import com.example.attendance_service.entity.StatusPointage;
import com.example.attendance_service.entity.StatutValidationHeuresSup;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class PointageResponseDTO {
    private Long idPointage;
    private Long employeId;
    private LocalDate datePointage;
    private Long creneauId;
    private LocalTime creneauDebut;
    private LocalTime creneauFin;
    private LocalTime heureArrivee;
    private LocalTime heureDepart;
    private Duration dureeRetard;
    private StatusPointage status;
    private Duration dureeTravaillee;
    private Duration dureeHeuresSup;
    private StatutValidationHeuresSup statutHeuresSup;
    private Duration dureeHeuresSupMajoree;
    private String motifRefusHeuresSup;
}
