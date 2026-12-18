package com.example.employes_service.controller;

import com.example.employes_service.dto.request.ProfilRequestDTO;
import com.example.employes_service.dto.response.ProfilResponseDTO;
import com.example.employes_service.service.ProfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profils")
@RequiredArgsConstructor
public class ProfilController {

    private final ProfilService profilService;

    @GetMapping
    public ResponseEntity<List<ProfilResponseDTO>> getProfils() {
        return ResponseEntity.ok(profilService.getAll());
    }

    @PostMapping
    public ResponseEntity<ProfilResponseDTO> create(@Valid @RequestBody ProfilRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profilService.create(dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProfilResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ProfilRequestDTO dto) {
        return ResponseEntity.ok(profilService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        profilService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
