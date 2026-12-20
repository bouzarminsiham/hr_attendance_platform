package com.example.attendance_service.service;

import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.exception.ForbiddenException;
import com.example.attendance_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Périmètre : qui peut consulter ou décider pour quel employé. */
@Component
@RequiredArgsConstructor
public class AccesService {

    private final CurrentUser currentUser;
    private final EmployeServiceClient employeClient;

    /** Consultation : RH et ADMINISTRATEUR (tous), l'employé lui-même, son manager direct. */
    public void verifierAccesEmploye(Long employeId) {
        if (currentUser.hasAnyRole("RH", "ADMINISTRATEUR")) {
            return;
        }
        Long moi = currentUser.employeId();
        if (moi != null && moi.equals(employeId)) {
            return;
        }
        if (moi != null && currentUser.hasAnyRole("MANAGER") && moi.equals(employeClient.getEmploye(employeId).managerId())) {
            return;
        }
        throw new ForbiddenException("Vous n'avez pas accès aux données de cet employé");
    }

    /** Décision (heures supplémentaires, corrections) : manager direct ou ADMINISTRATEUR, jamais pour soi-même. */
    public void verifierDecideur(Long employeId, Long managerId) {
        Long moi = currentUser.employeId();
        if (employeId.equals(moi)) {
            throw new ForbiddenException("Vous ne pouvez pas décider de vos propres données");
        }
        if (currentUser.hasAnyRole("ADMINISTRATEUR")) {
            return;
        }
        if (moi == null || !moi.equals(managerId)) {
            throw new ForbiddenException("Seul le manager direct de l'employé peut traiter cette demande");
        }
    }
}
