package com.example.attendance_service.mapper;

import com.example.attendance_service.dto.PointageResponseDTO;
import com.example.attendance_service.entity.Pointage;
import org.springframework.stereotype.Component;

@Component
public class PointageMapper {

    public PointageResponseDTO toResponseDTO(Pointage p) {
        PointageResponseDTO dto = new PointageResponseDTO();
        dto.setIdPointage(p.getIdPointage());
        dto.setEmployeId(p.getEmployeId());
        dto.setDatePointage(p.getDatePointage());
        dto.setCreneauId(p.getCreneauId());
        dto.setCreneauDebut(p.getCreneauDebut());
        dto.setCreneauFin(p.getCreneauFin());
        dto.setHeureArrivee(p.getHeureArrivee());
        dto.setHeureDepart(p.getHeureDepart());
        dto.setDureeRetard(p.getDureeRetard());
        dto.setStatus(p.getStatus());
        dto.setDureeTravaillee(p.getDureeTravaillee());
        dto.setDureeHeuresSup(p.getDureeHeuresSup());
        dto.setStatutHeuresSup(p.getStatutHeuresSup());
        dto.setDureeHeuresSupMajoree(p.getDureeHeuresSupMajoree());
        dto.setMotifRefusHeuresSup(p.getMotifRefusHeuresSup());
        return dto;
    }
}
