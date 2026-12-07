package com.example.auth_service.service;

import com.example.auth_service.dto.LoginRequest;
import com.example.auth_service.dto.LoginResponse;
import com.example.auth_service.entity.RevokedToken;
import com.example.auth_service.entity.User;
import com.example.auth_service.exception.InvalidCredentialsException;
import com.example.auth_service.repository.RevokedTokenRepository;
import com.example.auth_service.repository.UserRepository;
import com.example.auth_service.security.JwtProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException("Identifiants invalides"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Identifiants invalides");
        }

        if (!user.isActif()) {
            throw new InvalidCredentialsException("Compte désactivé");
        }

        return buildLoginResponse(user);
    }

    /** Rotation : l'ancien refresh token est révoqué, un nouveau couple de tokens est émis. */
    @Transactional
    public LoginResponse refresh(String refreshToken) {
        Claims claims = jwtProvider.validateAndParse(refreshToken);

        if (!"refresh".equals(claims.get("type"))) {
            throw new InvalidCredentialsException("Token invalide");
        }

        if (revokedTokenRepository.existsByJti(claims.getId())) {
            throw new InvalidCredentialsException("Token révoqué");
        }

        User user = userRepository.findByEmail(claims.getSubject())
                .orElseThrow(() -> new InvalidCredentialsException("Utilisateur introuvable"));

        if (!user.isActif()) {
            throw new InvalidCredentialsException("Compte désactivé");
        }

        revoke(claims);
        return buildLoginResponse(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        Claims claims = jwtProvider.validateAndParse(refreshToken);

        if (!"refresh".equals(claims.get("type"))) {
            throw new InvalidCredentialsException("Token invalide");
        }

        if (!revokedTokenRepository.existsByJti(claims.getId())) { // idempotent
            revoke(claims);
        }
    }

    private void revoke(Claims claims) {
        LocalDateTime expiry = claims.getExpiration().toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();

        revokedTokenRepository.save(RevokedToken.builder()
                .jti(claims.getId())
                .expiryDate(expiry)
                .revokedAt(LocalDateTime.now())
                .build());
    }

    private LoginResponse buildLoginResponse(User user) {
        String accessToken = jwtProvider.generateAccessToken(user);
        String newRefreshToken = jwtProvider.generateRefreshToken(user);
        long expiresIn = jwtProvider.getAccessTokenValidityMs() / 1000;

        return new LoginResponse(accessToken, newRefreshToken, expiresIn, user.isDoitChangerMotDePasse());
    }
}
