package com.example.employes_service.service;

import com.example.employes_service.dto.request.PosteRequestDTO;
import com.example.employes_service.dto.response.PosteResponseDTO;
import com.example.employes_service.entity.Poste;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.exception.NotFoundException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.EmployeRepository;
import com.example.employes_service.repository.PosteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PosteService {

    private final PosteRepository posteRepository;
    private final EmployeRepository employeRepository;
    private final ReferenceMapper mapper;

    // lecture : tout utilisateur connecté (listes de formulaires)
    @Transactional(readOnly = true)
    public List<PosteResponseDTO> getAll() {
        return posteRepository.findAll().stream().map(mapper::poste).toList();
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public PosteResponseDTO create(PosteRequestDTO dto) {
        String intitule = dto.getIntitule().trim();
        if (posteRepository.existsByIntituleIgnoreCase(intitule)) {
            throw new ConflictException("Le poste « " + intitule + " » existe déjà");
        }
        Poste poste = Poste.builder().intitule(intitule).description(dto.getDescription()).build();
        return mapper.poste(posteRepository.save(poste));
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public PosteResponseDTO update(Long id, PosteRequestDTO dto) {
        Poste poste = trouver(id);
        String intitule = dto.getIntitule().trim();
        if (posteRepository.existsByIntituleIgnoreCaseAndIdPosteNot(intitule, id)) {
            throw new ConflictException("Le poste « " + intitule + " » existe déjà");
        }
        poste.setIntitule(intitule);
        poste.setDescription(dto.getDescription());
        return mapper.poste(poste);
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void delete(Long id) {
        Poste poste = trouver(id);
        if (employeRepository.existsByPoste_IdPoste(id)) {
            throw new ConflictException("Ce poste est utilisé par des employés : impossible de le supprimer");
        }
        posteRepository.delete(poste);
    }

    private Poste trouver(Long id) {
        return posteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Poste introuvable : " + id));
    }
}
