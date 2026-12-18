package com.example.employes_service.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.util.List;

@Getter
@Setter
public class ProfilResponseDTO {
    private Long idProfil;
    private String nom;
    private List<DayOfWeek> joursTravailles;
    private List<CreneauResponseDTO> creneaux;
}
