package com.example.attendance_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Réponse de GET /internal/employes/{id} d'employee-service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EmployeInterne(Long idEmploye, boolean actif, Long managerId, Long departementId, ProfilInfo profil) {
}
