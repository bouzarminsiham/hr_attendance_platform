package com.example.employes_service.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StatutRequestDTO {

    @NotNull(message = "Le statut (actif) est obligatoire")
    private Boolean actif;
}
