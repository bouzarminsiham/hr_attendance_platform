package com.example.attendance_service.dto.response;

import com.example.attendance_service.entity.StatutJour;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.util.Map;

@Getter
@Setter
public class CumulMensuelResponseDTO {
    private Long employeId;
    private int annee;
    private int mois;
    private Duration dureeTravailleeTotal;
    private Duration dureeHeuresSupTotal;
    private Duration dureeManquanteTotal;
    private Map<StatutJour, Long> nombreJoursParStatut;
    private Duration dureeHeuresSupEnAttenteTotale;
}