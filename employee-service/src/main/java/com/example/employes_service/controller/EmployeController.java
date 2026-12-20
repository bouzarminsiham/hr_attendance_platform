package com.example.employes_service.controller;

import com.example.employes_service.dto.request.AffectationRequestDTO;
import com.example.employes_service.dto.request.CreateEmployeRequestDTO;
import com.example.employes_service.dto.request.StatutRequestDTO;
import com.example.employes_service.dto.request.UpdateEmployeRequestDTO;
import com.example.employes_service.dto.response.EmployeResponseDTO;
import com.example.employes_service.dto.response.ProfilResponseDTO;
import com.example.employes_service.service.EmployeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employes")
@RequiredArgsConstructor
public class EmployeController {

    private final EmployeService employeService;

    @PostMapping
    public ResponseEntity<EmployeResponseDTO> create(@Valid @RequestBody CreateEmployeRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeService.create(dto));
    }

    // ADMIN et RH : tous les employés ; MANAGER : son équipe uniquement (vue réduite)
    @GetMapping
    public ResponseEntity<Page<EmployeResponseDTO>> rechercher(
            @RequestParam(required = false) Long departementId,
            @RequestParam(required = false) Long posteId,
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) Boolean actif,
            @RequestParam(required = false) String q,
            Pageable pageable) {
        return ResponseEntity.ok(employeService.rechercher(departementId, posteId, managerId, actif, q, pageable));
    }

    @GetMapping("/me")
    public ResponseEntity<EmployeResponseDTO> getMonProfil() {
        return ResponseEntity.ok(employeService.getMonProfil());
    }

    // Profil horaire de l'employé connecté (créneaux utilisés par le formulaire de correction de pointage)
    @GetMapping("/me/profil")
    public ResponseEntity<ProfilResponseDTO> getMonProfilHoraire() {
        return ResponseEntity.ok(employeService.getMonProfilHoraire());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeResponseDTO> getEmploye(@PathVariable Long id) {
        return ResponseEntity.ok(employeService.getById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EmployeResponseDTO> update(@PathVariable Long id,
                                                     @Valid @RequestBody UpdateEmployeRequestDTO dto) {
        return ResponseEntity.ok(employeService.update(id, dto));
    }

    @PatchMapping("/{id}/assignment")
    public ResponseEntity<EmployeResponseDTO> affecter(@PathVariable Long id,
                                                       @Valid @RequestBody AffectationRequestDTO dto) {
        return ResponseEntity.ok(employeService.affecter(id, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<EmployeResponseDTO> changerStatut(@PathVariable Long id,
                                                            @Valid @RequestBody StatutRequestDTO dto) {
        return ResponseEntity.ok(employeService.changerStatut(id, dto.getActif()));
    }
}
