package com.example.employes_service.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
public class CreneauResponseDTO {
    private Long idCreneau;
    private LocalTime heureDebut;
    private LocalTime heureFin;
}
