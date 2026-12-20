package com.example.employes_service.controller;

import com.example.employes_service.dto.response.EmployeInterneDTO;
import com.example.employes_service.service.EmployeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Réservé aux autres services (clé X-Internal-Key). Non routé par le gateway. */
@RestController
@RequestMapping("/internal/employes")
@RequiredArgsConstructor
public class InternalEmployeController {

    private final EmployeService employeService;

    // ids des employés actifs (batch de clôture du pointage)
    @GetMapping("/actifs")
    public ResponseEntity<List<Long>> getActifs() {
        return ResponseEntity.ok(employeService.listerIdsActifs());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeInterneDTO> getEmploye(@PathVariable Long id) {
        return ResponseEntity.ok(employeService.getInfoInterne(id));
    }
}
