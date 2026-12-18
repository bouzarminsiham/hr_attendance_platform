package com.example.employes_service.mapper;

import com.example.employes_service.dto.request.CreateEmployeRequestDTO;
import com.example.employes_service.dto.response.EmployeResponseDTO;
import com.example.employes_service.entity.Employe;
import org.springframework.stereotype.Component;

@Component
public class EmployeMapper {

    // Ne fixe pas département / poste / profil / manager : le service les résout puis les affecte
    public Employe toEntity(CreateEmployeRequestDTO dto) {
        return Employe.builder()
                .matricule(dto.getMatricule())
                .lastName(dto.getLastName())
                .firstName(dto.getFirstName())
                .birthDate(dto.getBirthDate())
                .cin(dto.getCin())
                .dateEmbauche(dto.getDateEmbauche())
                .build();
    }

    // À appeler dans la transaction du service (département, poste, profil, manager sont LAZY)
    public EmployeResponseDTO toResponseDTO(Employe e) {
        EmployeResponseDTO dto = new EmployeResponseDTO();
        dto.setIdEmploye(e.getIdEmploye());
        dto.setMatricule(e.getMatricule());
        dto.setLastName(e.getLastName());
        dto.setFirstName(e.getFirstName());
        dto.setBirthDate(e.getBirthDate());
        dto.setCin(e.getCin());
        dto.setDateEmbauche(e.getDateEmbauche());
        dto.setActif(e.isActif());
        if (e.getDepartement() != null) {
            dto.setDepartementId(e.getDepartement().getIdDepartement());
            dto.setDepartementNom(e.getDepartement().getDepartementName());
        }
        if (e.getPoste() != null) {
            dto.setPosteId(e.getPoste().getIdPoste());
            dto.setPosteIntitule(e.getPoste().getIntitule());
        }
        if (e.getProfil() != null) {
            dto.setProfilId(e.getProfil().getIdProfil());
            dto.setProfilNom(e.getProfil().getNom());
        }
        if (e.getManager() != null) {
            dto.setManagerId(e.getManager().getIdEmploye());
        }
        return dto;
    }

    /** Vue réduite pour un manager : sans CIN ni date de naissance. */
    public EmployeResponseDTO toVueReduite(Employe e) {
        EmployeResponseDTO dto = toResponseDTO(e);
        dto.setCin(null);
        dto.setBirthDate(null);
        return dto;
    }
}
