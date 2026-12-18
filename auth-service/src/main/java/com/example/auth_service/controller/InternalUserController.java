package com.example.auth_service.controller;

import com.example.auth_service.dto.CreateEmployeAccountRequest;
import com.example.auth_service.dto.UpdateStatusRequest;
import com.example.auth_service.dto.UserResponse;
import com.example.auth_service.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Réservé à employee-service (en-tête X-Internal-Key). Non routé par le gateway. */
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserResponse> createCompteEmploye(@Valid @RequestBody CreateEmployeAccountRequest request) {
        return ResponseEntity.status(201).body(userService.createCompteEmploye(request));
    }

    @PatchMapping("/by-employe/{employeId}/status")
    public ResponseEntity<Void> updateStatusByEmploye(@PathVariable Long employeId,
                                                      @Valid @RequestBody UpdateStatusRequest request) {
        userService.setActifByEmployeId(employeId, request.actif());
        return ResponseEntity.noContent().build();
    }
}
