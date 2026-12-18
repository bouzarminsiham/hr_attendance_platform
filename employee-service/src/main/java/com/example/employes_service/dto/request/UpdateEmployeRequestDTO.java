package com.example.employes_service.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Modification partielle : seuls les champs renseignés sont modifiés. Le matricule ne change jamais. */
@Getter
@Setter
public class UpdateEmployeRequestDTO {

    @Size(min = 1, max = 100, message = "Le nom doit contenir entre 1 et 100 caractères")
    private String lastName;

    @Size(min = 1, max = 100, message = "Le prénom doit contenir entre 1 et 100 caractères")
    private String firstName;

    @Past(message = "La date de naissance doit être dans le passé")
    private LocalDate birthDate;

    @Pattern(regexp = "^[A-Z]{1,2}[0-9]{5,6}$", message = "Format de CIN invalide")
    private String cin;

    private LocalDate dateEmbauche;
}
