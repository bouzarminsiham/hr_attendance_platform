package com.example.attendance_service.controller;

import com.example.attendance_service.dto.response.CumulMensuelResponseDTO;
import com.example.attendance_service.dto.response.JourClotureResponseDTO;
import com.example.attendance_service.entity.JourCloture;
import com.example.attendance_service.exception.AucuneFicheEmployeException;
import com.example.attendance_service.security.CurrentUser;
import com.example.attendance_service.service.ClotureService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/attendance/cloture")
@RequiredArgsConstructor
public class ClotureController {

    private final ClotureService clotureService;
    private final CurrentUser currentUser;
    private final Clock clock;

    @GetMapping("/moi")
    public ResponseEntity<JourClotureResponseDTO> getMonJour(@RequestParam(required = false) LocalDate date) {
        JourCloture jour = clotureService.calculerEtEnregistrer(employeId(), date != null ? date : LocalDate.now(clock));
        JourClotureResponseDTO dto = new JourClotureResponseDTO();
        dto.setDateJour(jour.getDateJour());
        dto.setStatut(jour.getStatut());
        dto.setDureeTravaillee(jour.getDureeTravaillee());
        dto.setDureeHeuresSup(jour.getDureeHeuresSup());
        dto.setDureeManquante(jour.getDureeManquante());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/cumul")
    public ResponseEntity<CumulMensuelResponseDTO> getMonCumul(@RequestParam int annee, @RequestParam int mois) {
        return ResponseEntity.ok(clotureService.calculerCumul(employeId(), annee, mois));
    }

    private Long employeId() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return moi;
    }
}
