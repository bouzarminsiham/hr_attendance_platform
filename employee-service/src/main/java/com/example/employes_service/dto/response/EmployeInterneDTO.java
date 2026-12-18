package com.example.employes_service.dto.response;

import lombok.Getter;
import lombok.Setter;

/** Réponse de GET /internal/employes/{id}, destinée aux autres services (pointage, congés...). */
@Getter
@Setter
public class EmployeInterneDTO {
    private Long idEmploye;
    private boolean actif;
    private Long managerId;
    private Long departementId;
    private ProfilResponseDTO profil;
}
