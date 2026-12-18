package com.example.employes_service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Vue complète (ADMIN, RH, ou l'employé lui-même). La vue réduite d'un manager omet cin et birthDate (null). */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmployeResponseDTO {

    private Long idEmploye;
    private String matricule;
    private String lastName;
    private String firstName;
    private LocalDate birthDate;
    private String cin;
    private LocalDate dateEmbauche;
    private boolean actif;

    private Long departementId;
    private String departementNom;

    private Long posteId;
    private String posteIntitule;

    private Long profilId;
    private String profilNom;

    private Long managerId;
}
