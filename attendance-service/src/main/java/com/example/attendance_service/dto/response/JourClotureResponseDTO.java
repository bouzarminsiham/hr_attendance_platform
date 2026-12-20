package com.example.attendance_service.dto.response;

import com.example.attendance_service.entity.StatutJour;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDate;

@Getter
@Setter
public class JourClotureResponseDTO {
    private LocalDate dateJour;
    private StatutJour statut;
    private Duration dureeTravaillee;
    private Duration dureeHeuresSup;
    private Duration dureeManquante;
}