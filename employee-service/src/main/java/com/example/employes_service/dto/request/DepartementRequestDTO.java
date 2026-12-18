package com.example.employes_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartementRequestDTO {

    @NotBlank(message = "Le nom du département est obligatoire")
    @Size(max = 100, message = "Le nom du département ne doit pas dépasser 100 caractères")
    private String departementName;
}
