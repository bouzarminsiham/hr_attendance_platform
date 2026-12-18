package com.example.employes_service.controller;

import com.example.employes_service.dto.request.CreneauRequestDTO;
import com.example.employes_service.dto.response.CreneauResponseDTO;
import com.example.employes_service.service.CreneauService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/creneaux")
@RequiredArgsConstructor
public class CreneauController {

    private final CreneauService creneauService;

    @GetMapping
    public ResponseEntity<List<CreneauResponseDTO>> getCreneaux() {
        return ResponseEntity.ok(creneauService.getAll());
    }

    @PostMapping
    public ResponseEntity<CreneauResponseDTO> create(@Valid @RequestBody CreneauRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(creneauService.create(dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        creneauService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
