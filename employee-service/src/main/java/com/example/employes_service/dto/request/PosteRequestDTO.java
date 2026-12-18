package com.example.employes_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PosteRequestDTO {

    @NotBlank(message = "L'intitulé du poste est obligatoire")
    @Size(max = 100, message = "L'intitulé ne doit pas dépasser 100 caractères")
    private String intitule;

    @Size(max = 255, message = "La description ne doit pas dépasser 255 caractères")
    private String description;
}
