package com.example.auth_service.service;

import com.example.auth_service.dto.LoginRequest;
import com.example.auth_service.dto.LoginResponse;
import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.exception.InvalidCredentialsException;
import com.example.auth_service.security.JwtProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.auth_service.repository.RevokedTokenRepository;
import com.example.auth_service.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RevokedTokenRepository revokedTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtProvider jwtProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    void login_withValidCredentials_shouldReturnTokens() {
        User user = User.builder()
                .idUser(1L)
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        LoginRequest request = new LoginRequest("test@example.com", "plainPassword");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plainPassword", "hashedPassword")).thenReturn(true);
        when(jwtProvider.generateAccessToken(user)).thenReturn("access-token");
        when(jwtProvider.generateRefreshToken(user)).thenReturn("refresh-token");
        when(jwtProvider.getAccessTokenValidityMs()).thenReturn(900000L);

        LoginResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.expiresIn()).isEqualTo(900L);
    }

    @Test
    void login_withNonExistentEmail_shouldThrowInvalidCredentials() {
        LoginRequest request = new LoginRequest("unknown@example.com", "anyPassword");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withWrongPassword_shouldThrowInvalidCredentials() {
        User user = User.builder()
                .idUser(1L)
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        LoginRequest request = new LoginRequest("test@example.com", "wrongPassword");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "hashedPassword")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withDeactivatedAccount_shouldThrowInvalidCredentials() {
        User user = User.builder()
                .idUser(1L)
                .email("test@example.com")
                 .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(false)
                .build();

        LoginRequest request = new LoginRequest("test@example.com", "plainPassword");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plainPassword", "hashedPassword")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}