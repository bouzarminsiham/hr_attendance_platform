package com.example.auth_service.dto;

import com.example.auth_service.entity.RoleUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Appel interne d'employee-service : le mot de passe est généré ici et envoyé par email. */
public record CreateEmployeAccountRequest(
        @NotBlank @Email String email,
        @NotNull RoleUser roleUser,
        @NotNull Long employeId
) {}
