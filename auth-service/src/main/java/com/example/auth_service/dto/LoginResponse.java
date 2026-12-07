package com.example.auth_service.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        long expiresIn, // en secondes, utile pour que le front planifie le refresh
        boolean doitChangerMotDePasse
) {}