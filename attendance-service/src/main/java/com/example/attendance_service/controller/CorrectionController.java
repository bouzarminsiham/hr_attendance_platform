package com.example.attendance_service.controller;

import com.example.attendance_service.dto.request.DemandeCorrectionRequestDTO;
import com.example.attendance_service.dto.request.RefusRequestDTO;
import com.example.attendance_service.dto.response.DemandeCorrectionResponseDTO;
import com.example.attendance_service.service.CorrectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance/corrections")
@RequiredArgsConstructor
public class CorrectionController {

    private final CorrectionService correctionService;

    @PostMapping
    public ResponseEntity<DemandeCorrectionResponseDTO> creer(@Valid @RequestBody DemandeCorrectionRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(correctionService.creer(dto));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<DemandeCorrectionResponseDTO>> mesDemandes() {
        return ResponseEntity.ok(correctionService.getMesDemandes());
    }

    // MANAGER : son équipe directe ; ADMINISTRATEUR : toutes
    @GetMapping("/pending")
    public ResponseEntity<List<DemandeCorrectionResponseDTO>> enAttente() {
        return ResponseEntity.ok(correctionService.getEnAttente());
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<DemandeCorrectionResponseDTO> valider(@PathVariable Long id) {
        return ResponseEntity.ok(correctionService.valider(id));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<DemandeCorrectionResponseDTO> refuser(@PathVariable Long id,
                                                                @Valid @RequestBody RefusRequestDTO dto) {
        return ResponseEntity.ok(correctionService.refuser(id, dto.getMotif()));
    }
}
