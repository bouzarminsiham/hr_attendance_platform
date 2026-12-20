package com.example.attendance_service.dto.response;

import com.example.attendance_service.entity.MotifAnomalie;
import com.example.attendance_service.entity.StatutJour;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDate;

@Getter
@Setter
public class JourCalendrierDTO {
    private LocalDate date;
    private StatutJour statut;       // null si férié ou weekend
    private boolean weekend;
    private boolean ferie;
    private String libelleFerie;     // rempli seulement si ferie=true
    private MotifAnomalie motifAnomalie; // rempli pour les jours en ANOMALIE ou IRREGULIER
    private Duration dureeTravaillee;
    private Duration dureeHeuresSup;
}