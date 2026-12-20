package com.example.attendance_service.controller;

import com.example.attendance_service.dto.response.CalendrierMensuelResponseDTO;
import com.example.attendance_service.exception.AucuneFicheEmployeException;
import com.example.attendance_service.security.CurrentUser;
import com.example.attendance_service.service.AccesService;
import com.example.attendance_service.service.CalendrierService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/attendance/calendrier")
@RequiredArgsConstructor
public class CalendrierController {

    private final CalendrierService calendrierService;
    private final AccesService accesService;
    private final CurrentUser currentUser;

    @GetMapping("/moi")
    public ResponseEntity<CalendrierMensuelResponseDTO> getMonCalendrier(@RequestParam String mois) {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return ResponseEntity.ok(calendrierService.getCalendrier(moi, YearMonth.parse(mois)));
    }

    // RH et ADMINISTRATEUR : tous ; MANAGER : son équipe directe
    @GetMapping("/employe/{employeId}")
    public ResponseEntity<CalendrierMensuelResponseDTO> getCalendrierEmploye(@PathVariable Long employeId,
                                                                           @RequestParam String mois) {
        accesService.verifierAccesEmploye(employeId);
        return ResponseEntity.ok(calendrierService.getCalendrier(employeId, YearMonth.parse(mois)));
    }
}
