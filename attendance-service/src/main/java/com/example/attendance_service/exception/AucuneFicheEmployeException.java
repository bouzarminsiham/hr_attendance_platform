package com.example.attendance_service.exception;

import org.springframework.http.HttpStatus;

public class AucuneFicheEmployeException extends BusinessException {
    public AucuneFicheEmployeException() {
        super(HttpStatus.NOT_FOUND, "AUCUNE_FICHE_EMPLOYE", "Ce compte n'est associé à aucune fiche employé");
    }
}
