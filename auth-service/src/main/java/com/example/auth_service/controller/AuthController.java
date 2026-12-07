package com.example.auth_service.controller;

import com.example.auth_service.dto.*;
import com.example.auth_service.service.AuthService;
import com.example.auth_service.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    // ---------- authentification ----------

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/changer-mot-de-passe")
    public ResponseEntity<Void> changerMotDePasse(@Valid @RequestBody ChangerMotDePasseRequest request) {
        userService.changerMotDePasse(request.ancienMotDePasse(), request.nouveauMotDePasse());
        return ResponseEntity.noContent().build();
    }

    // ---------- utilisateurs ----------

    @GetMapping("/users/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        return ResponseEntity.ok(userService.getCurrentUser());
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(userService.listUsers());
    }

    // un RH ne peut pas créer un ADMINISTRATEUR (contrôlé dans UserService)
    @PostMapping("/users")
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(201).body(userService.createUser(request));
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ResponseEntity<UserResponse> updateRole(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateRoleRequest request) {
        return ResponseEntity.ok(userService.updateRole(id, request.role()));
    }

    // activer / désactiver un compte (un RH ne peut pas toucher à un administrateur)
    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public ResponseEntity<Void> updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody UpdateStatusRequest request) {
        userService.setActif(id, request.actif());
        return ResponseEntity.noContent().build();
    }

    // appelé par employee-service quand un employé est désactivé / réactivé
    @PatchMapping("/users/by-employe/{employeId}/status")
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public ResponseEntity<Void> updateStatusByEmploye(@PathVariable Long employeId,
                                                      @Valid @RequestBody UpdateStatusRequest request) {
        userService.setActifByEmployeId(employeId, request.actif());
        return ResponseEntity.noContent().build();
    }
}
