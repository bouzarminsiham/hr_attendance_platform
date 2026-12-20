package com.example.attendance_service.controller;

import com.example.attendance_service.dto.request.JourFerieRequestDTO;
import com.example.attendance_service.entity.JourFerie;
import com.example.attendance_service.exception.ConflictException;
import com.example.attendance_service.repository.JourFerieRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance/jours-feries")
@RequiredArgsConstructor
public class JourFerieController {

    private final JourFerieRepository jourFerieRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ResponseEntity<JourFerie> ajouter(@Valid @RequestBody JourFerieRequestDTO dto) {
        if (jourFerieRepository.findByDate(dto.getDate()).isPresent()) {
            throw new ConflictException("Ce jour férié existe déjà");
        }
        JourFerie ferie = jourFerieRepository.save(JourFerie.builder().date(dto.getDate()).libelle(dto.getLibelle().trim()).build());
        return ResponseEntity.status(HttpStatus.CREATED).body(ferie);
    }

    @GetMapping
    public ResponseEntity<List<JourFerie>> lister() {
        return ResponseEntity.ok(jourFerieRepository.findAll());
    }
}
