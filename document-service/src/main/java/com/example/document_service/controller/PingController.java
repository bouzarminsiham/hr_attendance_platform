package com.example.document_service.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.document_service.security.CurrentUser;

import lombok.RequiredArgsConstructor;

/**
 * Endpoint TEMPORAIRE de vérification (étape 1) : prouve que le JWT transmis par le gateway
 * est accepté et que le rôle / l'employeId sont bien lus. À supprimer à l'étape 2.
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class PingController {

    private final CurrentUser currentUser;

    @GetMapping("/ping")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of(
                "service", "document-service",
                "employeId", String.valueOf(currentUser.employeId()),
                "estRH", currentUser.hasAnyRole("RH")));
    }
}
