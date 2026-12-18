package com.example.employes_service.service;

import com.example.employes_service.dto.request.CreneauRequestDTO;
import com.example.employes_service.dto.response.CreneauResponseDTO;
import com.example.employes_service.entity.Creneau;
import com.example.employes_service.exception.BadRequestException;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.exception.NotFoundException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.CreneauRepository;
import com.example.employes_service.repository.ProfilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Un créneau est partagé entre profils : il ne se modifie pas, on le supprime et on le recrée. */
@Service
@RequiredArgsConstructor
@Transactional
public class CreneauService {

    private final CreneauRepository creneauRepository;
    private final ProfilRepository profilRepository;
    private final ReferenceMapper mapper;

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    @Transactional(readOnly = true)
    public List<CreneauResponseDTO> getAll() {
        return creneauRepository.findAllByOrderByHeureDebutAsc().stream().map(mapper::creneau).toList();
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public CreneauResponseDTO create(CreneauRequestDTO dto) {
        if (!dto.getHeureFin().isAfter(dto.getHeureDebut())) {
            throw new BadRequestException("L'heure de fin doit être après l'heure de début");
        }
        if (creneauRepository.existsByHeureDebutAndHeureFin(dto.getHeureDebut(), dto.getHeureFin())) {
            throw new ConflictException("Ce créneau existe déjà");
        }
        Creneau c = Creneau.builder().heureDebut(dto.getHeureDebut()).heureFin(dto.getHeureFin()).build();
        return mapper.creneau(creneauRepository.save(c));
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void delete(Long id) {
        Creneau c = creneauRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + id));
        if (profilRepository.utiliseCreneau(id)) {
            throw new ConflictException("Ce créneau est utilisé par un profil : impossible de le supprimer");
        }
        creneauRepository.delete(c);
    }
}
