package com.example.auth_service.dto;

import com.example.auth_service.entity.RoleUser;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * motDePasseTemporaire n'est renseigné qu'à la création d'un compte sans mot de passe fourni
 * (affiché une seule fois à l'administrateur / au RH qui crée le compte).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        Long idUser,
        String email,
        RoleUser roleUser,
        boolean actif,
        LocalDateTime creationDate,
        Long employeId,
        String motDePasseTemporaire
) {}
