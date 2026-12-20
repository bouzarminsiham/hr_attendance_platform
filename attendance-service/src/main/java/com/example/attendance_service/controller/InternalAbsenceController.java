package com.example.attendance_service.controller;

import com.example.attendance_service.dto.request.AbsenceValideeRequestDTO;
import com.example.attendance_service.service.AbsenceValideeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Réservé à leave-service (clé X-Internal-Key). Non routé par le gateway. Idempotent. */
@RestController
@RequestMapping("/internal/absences")
@RequiredArgsConstructor
public class InternalAbsenceController {

    private final AbsenceValideeService service;

    @PutMapping("/{demandeId}")
    public ResponseEntity<Void> publier(@PathVariable Long demandeId, @Valid @RequestBody AbsenceValideeRequestDTO dto) {
        service.publier(demandeId, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{demandeId}")
    public ResponseEntity<Void> annuler(@PathVariable Long demandeId) {
        service.annuler(demandeId);
        return ResponseEntity.noContent().build();
    }
}
