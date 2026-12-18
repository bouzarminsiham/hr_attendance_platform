package com.example.employes_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.util.Set;

@Getter
@Setter
public class ProfilRequestDTO {

    @NotBlank(message = "Le nom du profil est obligatoire")
    @Size(max = 100, message = "Le nom du profil ne doit pas dépasser 100 caractères")
    private String nom;

    @NotEmpty(message = "Au moins un jour travaillé est obligatoire")
    private Set<DayOfWeek> joursTravailles;

    @NotEmpty(message = "Au moins un créneau est obligatoire")
    private Set<Long> creneauIds;
}
