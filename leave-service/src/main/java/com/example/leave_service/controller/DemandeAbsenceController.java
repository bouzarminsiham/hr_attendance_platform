package com.example.leave_service.controller;

import com.example.leave_service.dto.AnnulationRequestDTO;
import com.example.leave_service.dto.DemandeRequestDTO;
import com.example.leave_service.dto.DemandeResponseDTO;
import com.example.leave_service.dto.RefusRequestDTO;
import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.service.DemandeAbsenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class DemandeAbsenceController {

    private final DemandeAbsenceService service;

    @PostMapping
    public ResponseEntity<DemandeResponseDTO> creer(@Valid @RequestBody DemandeRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(dto));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<DemandeResponseDTO>> mesDemandes() {
        return ResponseEntity.ok(service.mesDemandes());
    }

    // MANAGER : son équipe ; ADMINISTRATEUR : toutes
    @GetMapping("/pending-manager")
    public ResponseEntity<List<DemandeResponseDTO>> enAttenteManager() {
        return ResponseEntity.ok(service.enAttenteManager());
    }

    // RH / ADMINISTRATEUR : toutes les demandes, filtrables (ex. ?statut=EN_ATTENTE_RH)
    @GetMapping
    public ResponseEntity<Page<DemandeResponseDTO>> lister(@RequestParam(required = false) StatutDemande statut,
                                                           @RequestParam(required = false) Long employeId,
                                                           Pageable pageable) {
        return ResponseEntity.ok(service.lister(statut, employeId, pageable));
    }

    @PatchMapping("/{id}/approve-manager")
    public ResponseEntity<DemandeResponseDTO> approuverManager(@PathVariable Long id) {
        return ResponseEntity.ok(service.approuverManager(id));
    }

    @PatchMapping("/{id}/approve-rh")
    public ResponseEntity<DemandeResponseDTO> approuverRh(@PathVariable Long id) {
        return ResponseEntity.ok(service.approuverRh(id));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<DemandeResponseDTO> refuser(@PathVariable Long id, @Valid @RequestBody RefusRequestDTO dto) {
        return ResponseEntity.ok(service.refuser(id, dto.getMotif()));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<DemandeResponseDTO> annuler(@PathVariable Long id,
                                                      @Valid @RequestBody(required = false) AnnulationRequestDTO dto) {
        return ResponseEntity.ok(service.annuler(id, dto == null ? null : dto.getMotif()));
    }
}
