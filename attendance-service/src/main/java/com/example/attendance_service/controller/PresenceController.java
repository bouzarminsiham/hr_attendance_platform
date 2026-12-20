package com.example.attendance_service.controller;

import com.example.attendance_service.dto.response.JourPresenceResponseDTO;
import com.example.attendance_service.entity.StatutJour;
import com.example.attendance_service.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance/presence")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    // RH / ADMINISTRATEUR : journées clôturées, ex. ?du=2026-12-01&au=2026-12-19&statut=RETARD&statut=ANOMALIE&employeId=3
    @GetMapping
    public ResponseEntity<Page<JourPresenceResponseDTO>> rechercher(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(required = false) List<StatutJour> statut,
            @RequestParam(required = false) Long employeId,
            Pageable pageable) {
        return ResponseEntity.ok(presenceService.rechercher(du, au, statut, employeId, pageable));
    }
}
