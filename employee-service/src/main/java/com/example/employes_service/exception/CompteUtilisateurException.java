package com.example.employes_service.exception;

import org.springframework.http.HttpStatus;

/** Échec d'un appel à auth-service : 409 si le compte existe déjà, 502 sinon. */
public class CompteUtilisateurException extends BusinessException {
    public CompteUtilisateurException(String message, int httpStatus) {
        super(HttpStatus.valueOf(httpStatus), "COMPTE_UTILISATEUR_ECHEC", message);
    }
}
