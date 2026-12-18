package com.example.employes_service.dto.request;

import com.example.employes_service.dto.RoleUtilisateur;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class CreateEmployeRequestDTO {

    @NotBlank(message = "Le matricule est obligatoire")
    @Size(max = 50, message = "Le matricule ne doit pas dépasser 50 caractères")
    private String matricule;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
    private String lastName;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères")
    private String firstName;

    @Past(message = "La date de naissance doit être dans le passé")
    private LocalDate birthDate;

    @NotBlank(message = "Le CIN est obligatoire")
    @Pattern(regexp = "^[A-Z]{1,2}[0-9]{5,6}$", message = "Format de CIN invalide")
    private String cin;

    @NotNull(message = "La date d'embauche est obligatoire")
    private LocalDate dateEmbauche;

    @NotNull(message = "Le département est obligatoire")
    private Long departementId;

    @NotNull(message = "Le poste est obligatoire")
    private Long posteId;

    @NotNull(message = "Le profil horaire est obligatoire")
    private Long profilId;

    // facultatif : un employé peut ne pas avoir de manager tout de suite
    private Long managerId;

    // transmis à auth-service pour créer le compte (non stockés ici)
    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format d'email invalide")
    @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères")
    private String email;

    @NotNull(message = "Le rôle est obligatoire")
    private RoleUtilisateur role;
}
