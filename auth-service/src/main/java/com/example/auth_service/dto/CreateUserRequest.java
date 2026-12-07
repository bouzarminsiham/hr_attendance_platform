package com.example.auth_service.dto;

import com.example.auth_service.entity.RoleUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères") String password, // optionnel désormais
        @NotNull RoleUser roleUser,
        Long employeId // optionnel : renseigné seulement quand employes-service appelle cet endpoint
) {}