package com.example.employes_service.mapper;

import com.example.employes_service.dto.response.CreneauResponseDTO;
import com.example.employes_service.dto.response.DepartementResponseDTO;
import com.example.employes_service.dto.response.PosteResponseDTO;
import com.example.employes_service.dto.response.ProfilResponseDTO;
import com.example.employes_service.entity.Creneau;
import com.example.employes_service.entity.Departement;
import com.example.employes_service.entity.Poste;
import com.example.employes_service.entity.Profil;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** Départements, postes, créneaux, profils. */
@Component
public class ReferenceMapper {

    public DepartementResponseDTO departement(Departement d, long nombreEmployesActifs) {
        DepartementResponseDTO dto = new DepartementResponseDTO();
        dto.setIdDepartement(d.getIdDepartement());
        dto.setDepartementName(d.getDepartementName());
        dto.setActif(d.isActif());
        dto.setNombreEmployesActifs(nombreEmployesActifs);
        return dto;
    }

    public PosteResponseDTO poste(Poste p) {
        PosteResponseDTO dto = new PosteResponseDTO();
        dto.setIdPoste(p.getIdPoste());
        dto.setIntitule(p.getIntitule());
        dto.setDescription(p.getDescription());
        return dto;
    }

    public CreneauResponseDTO creneau(Creneau c) {
        CreneauResponseDTO dto = new CreneauResponseDTO();
        dto.setIdCreneau(c.getIdCreneau());
        dto.setHeureDebut(c.getHeureDebut());
        dto.setHeureFin(c.getHeureFin());
        return dto;
    }

    public ProfilResponseDTO profil(Profil p) {
        ProfilResponseDTO dto = new ProfilResponseDTO();
        dto.setIdProfil(p.getIdProfil());
        dto.setNom(p.getNom());
        dto.setJoursTravailles(p.getJoursTravailles().stream().sorted().toList());
        dto.setCreneaux(p.getCreneaux().stream()
                .sorted(Comparator.comparing(Creneau::getHeureDebut))
                .map(this::creneau)
                .toList());
        return dto;
    }
}
