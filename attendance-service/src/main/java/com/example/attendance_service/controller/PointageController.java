package com.example.attendance_service.controller;

import com.example.attendance_service.dto.PointageResponseDTO;
import com.example.attendance_service.dto.request.RefusRequestDTO;
import com.example.attendance_service.dto.request.ScannerRequestDTO;
import com.example.attendance_service.service.PointageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance/pointages")
@RequiredArgsConstructor
public class PointageController {

    private final PointageService pointageService;

    @PostMapping("/arrivee")
    public ResponseEntity<PointageResponseDTO> pointerArrivee() {
        return ResponseEntity.ok(pointageService.arriver());
    }

    @PostMapping("/depart")
    public ResponseEntity<PointageResponseDTO> pointerDepart() {
        return ResponseEntity.ok(pointageService.partir());
    }

    @PostMapping("/scanner")
    public ResponseEntity<PointageResponseDTO> scanner(@Valid @RequestBody ScannerRequestDTO dto) {
        return ResponseEntity.ok(pointageService.scanner(dto.getJeton()));
    }

    // QR code affiché sur l'écran d'entrée : endpoint PUBLIC (voir SecurityConfig et gateway).
    // Chaque appel produit un jeton à usage unique valable 10 s ; l'écran doit rappeler l'URL toutes les ~10 s.
    // no-store : un navigateur ou un proxy ne doit jamais resservir un ancien QR code.
    @GetMapping(value = "/qr-code/genere", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> genererQrCode() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(pointageService.genererQrCode());
    }

    @GetMapping("/moi")
    public ResponseEntity<List<PointageResponseDTO>> mesPointagesDuJour() {
        return ResponseEntity.ok(pointageService.getMesPointagesDuJour());
    }

    @GetMapping("/employe/{employeId}")
    public ResponseEntity<List<PointageResponseDTO>> pointagesEmploye(@PathVariable Long employeId) {
        return ResponseEntity.ok(pointageService.getPointagesEmploye(employeId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PointageResponseDTO> getPointage(@PathVariable Long id) {
        return ResponseEntity.ok(pointageService.getPointage(id));
    }

    @GetMapping
    public ResponseEntity<List<PointageResponseDTO>> getAllPointages() {
        return ResponseEntity.ok(pointageService.getAllPointages());
    }

    @GetMapping("/retards")
    public ResponseEntity<List<PointageResponseDTO>> getAllRetards() {
        return ResponseEntity.ok(pointageService.getAllRetards());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        pointageService.supprimerPointage(id);
        return ResponseEntity.noContent().build();
    }

    // MANAGER : son équipe directe ; ADMINISTRATEUR : tout
    @GetMapping("/heures-sup/en-attente")
    public ResponseEntity<List<PointageResponseDTO>> heuresSupEnAttente() {
        return ResponseEntity.ok(pointageService.getHeuresSupEnAttente());
    }

    @PatchMapping("/{id}/valider-heures-sup")
    public ResponseEntity<PointageResponseDTO> validerHeuresSup(@PathVariable Long id) {
        return ResponseEntity.ok(pointageService.validerHeuresSup(id));
    }

    @PatchMapping("/{id}/refuser-heures-sup")
    public ResponseEntity<PointageResponseDTO> refuserHeuresSup(@PathVariable Long id,
                                                                @Valid @RequestBody RefusRequestDTO dto) {
        return ResponseEntity.ok(pointageService.refuserHeuresSup(id, dto.getMotif()));
    }
}
