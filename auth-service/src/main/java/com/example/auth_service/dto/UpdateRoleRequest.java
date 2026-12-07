package com.example.auth_service.dto;

import com.example.auth_service.entity.RoleUser;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(
        @NotNull RoleUser role
) {}