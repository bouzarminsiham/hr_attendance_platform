package com.example.employes_service.controller;

import com.example.employes_service.dto.request.DepartementRequestDTO;
import com.example.employes_service.dto.request.StatutRequestDTO;
import com.example.employes_service.dto.response.DepartementResponseDTO;
import com.example.employes_service.service.DepartementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departements")
@RequiredArgsConstructor
public class DepartementController {

    private final DepartementService departementService;

    @GetMapping
    public ResponseEntity<List<DepartementResponseDTO>> getDepartements(@RequestParam(required = false) Boolean actif) {
        return ResponseEntity.ok(departementService.getAll(actif));
    }

    @PostMapping
    public ResponseEntity<DepartementResponseDTO> create(@Valid @RequestBody DepartementRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departementService.create(dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DepartementResponseDTO> update(@PathVariable Long id,
                                                         @Valid @RequestBody DepartementRequestDTO dto) {
        return ResponseEntity.ok(departementService.update(id, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DepartementResponseDTO> changerStatut(@PathVariable Long id,
                                                                @Valid @RequestBody StatutRequestDTO dto) {
        return ResponseEntity.ok(departementService.changerStatut(id, dto.getActif()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departementService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
