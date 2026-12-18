package com.example.auth_service.service;

/** Publié quand un compte employé vient d'être créé ; le mot de passe temporaire n'existe qu'ici et dans l'email. */
public record CompteCreeEvent(String email, String motDePasseTemporaire) {
}
