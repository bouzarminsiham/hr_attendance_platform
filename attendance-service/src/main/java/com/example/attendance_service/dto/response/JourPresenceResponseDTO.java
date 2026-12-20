package com.example.attendance_service.dto.response;

import com.example.attendance_service.entity.MotifAnomalie;
import com.example.attendance_service.entity.StatutJour;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDate;

/** Une journée clôturée d'un employé, vue RH (écran Présence). */
@Getter
@Setter
public class JourPresenceResponseDTO {
    private Long idJourCloture;
    private Long employeId;
    private LocalDate dateJour;
    private StatutJour statut;
    private MotifAnomalie motifAnomalie;
    private Duration dureeTravaillee;
    private Duration dureeManquante;
    private Duration dureeHeuresSup;
    private Duration dureeHeuresSupEnAttente;
}
