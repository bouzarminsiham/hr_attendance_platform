package com.example.auth_service.dto;

import com.example.auth_service.entity.RoleUser;

import java.time.LocalDateTime;

public record UserResponse(
        Long idUser,
        String email,
        RoleUser roleUser,
        boolean actif,
        LocalDateTime creationDate,
        Long employeId
) {}
