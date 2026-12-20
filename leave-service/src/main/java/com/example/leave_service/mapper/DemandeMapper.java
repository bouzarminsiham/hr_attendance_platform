package com.example.leave_service.mapper;

import com.example.leave_service.dto.DemandeResponseDTO;
import com.example.leave_service.entity.DemandeAbsence;
import org.springframework.stereotype.Component;

@Component
public class DemandeMapper {

    public DemandeResponseDTO toResponse(DemandeAbsence d) {
        DemandeResponseDTO dto = new DemandeResponseDTO();
        dto.setIdDemande(d.getIdDemande());
        dto.setEmployeId(d.getEmployeId());
        dto.setManagerId(d.getManagerId());
        dto.setType(d.getType());
        dto.setDateDebut(d.getDateDebut());
        dto.setDateFin(d.getDateFin());
        dto.setMotif(d.getMotif());
        dto.setStatut(d.getStatut());
        dto.setMotifDecision(d.getMotifDecision());
        dto.setDateCreation(d.getDateCreation());
        dto.setValideeLe(d.getValideeLe());
        dto.setPointageAJour(d.isPointageAJour());
        return dto;
    }
}
