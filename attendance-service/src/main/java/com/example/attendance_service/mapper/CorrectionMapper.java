package com.example.attendance_service.mapper;

import com.example.attendance_service.dto.response.DemandeCorrectionResponseDTO;
import com.example.attendance_service.entity.DemandeCorrection;
import org.springframework.stereotype.Component;

@Component
public class CorrectionMapper {

    public DemandeCorrectionResponseDTO toResponseDTO(DemandeCorrection d) {
        DemandeCorrectionResponseDTO dto = new DemandeCorrectionResponseDTO();
        dto.setIdCorrection(d.getIdCorrection());
        dto.setEmployeId(d.getEmployeId());
        dto.setManagerId(d.getManagerId());
        dto.setDateConcernee(d.getDateConcernee());
        dto.setCreneauId(d.getCreneauId());
        dto.setHeureArriveeProposee(d.getHeureArriveeProposee());
        dto.setHeureDepartProposee(d.getHeureDepartProposee());
        dto.setMotif(d.getMotif());
        dto.setStatut(d.getStatut());
        dto.setMotifRefus(d.getMotifRefus());
        dto.setDateCreation(d.getDateCreation());
        return dto;
    }
}
