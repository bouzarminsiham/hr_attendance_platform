package com.example.leave_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Réponse de GET /internal/employes/{id} d'employee-service (champs utiles ici). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EmployeInfo(Long idEmploye, boolean actif, Long managerId) {
}
