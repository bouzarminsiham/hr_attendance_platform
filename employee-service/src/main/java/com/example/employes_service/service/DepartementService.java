package com.example.employes_service.service;

import com.example.employes_service.dto.request.DepartementRequestDTO;
import com.example.employes_service.dto.response.DepartementResponseDTO;
import com.example.employes_service.entity.Departement;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.exception.NotFoundException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.DepartementRepository;
import com.example.employes_service.repository.EmployeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class DepartementService {

    private final DepartementRepository departementRepository;
    private final EmployeRepository employeRepository;
    private final ReferenceMapper mapper;

    // lecture : tout utilisateur connecté (listes de formulaires)
    @Transactional(readOnly = true)
    public List<DepartementResponseDTO> getAll(Boolean actif) {
        Map<Long, Long> comptes = new HashMap<>();
        for (Object[] ligne : employeRepository.compterActifsParDepartement()) {
            comptes.put((Long) ligne[0], (Long) ligne[1]);
        }
        return departementRepository.findAll().stream()
                .filter(d -> actif == null || d.isActif() == actif)
                .map(d -> mapper.departement(d, comptes.getOrDefault(d.getIdDepartement(), 0L)))
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public DepartementResponseDTO create(DepartementRequestDTO dto) {
        String nom = dto.getDepartementName().trim();
        if (departementRepository.existsByDepartementNameIgnoreCase(nom)) {
            throw new ConflictException("Le département « " + nom + " » existe déjà");
        }
        Departement d = departementRepository.save(Departement.builder().departementName(nom).build());
        return mapper.departement(d, 0);
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public DepartementResponseDTO update(Long id, DepartementRequestDTO dto) {
        Departement d = trouver(id);
        String nom = dto.getDepartementName().trim();
        if (departementRepository.existsByDepartementNameIgnoreCaseAndIdDepartementNot(nom, id)) {
            throw new ConflictException("Le département « " + nom + " » existe déjà");
        }
        d.setDepartementName(nom);
        return mapper.departement(d, compterActifs(id));
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public DepartementResponseDTO changerStatut(Long id, boolean actif) {
        Departement d = trouver(id);
        if (!actif && employeRepository.existsByDepartement_IdDepartementAndActifTrue(id)) {
            throw new ConflictException("Ce département a encore des employés actifs : impossible de le désactiver");
        }
        d.setActif(actif);
        return mapper.departement(d, compterActifs(id));
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void delete(Long id) {
        Departement d = trouver(id);
        if (employeRepository.existsByDepartement_IdDepartement(id)) {
            throw new ConflictException(
                    "Ce département est utilisé par des employés (même désactivés) : impossible de le supprimer");
        }
        departementRepository.delete(d);
    }

    private Departement trouver(Long id) {
        return departementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Département introuvable : " + id));
    }

    private long compterActifs(Long id) {
        return employeRepository.compterActifsParDepartement().stream()
                .filter(l -> id.equals(l[0]))
                .map(l -> (Long) l[1])
                .findFirst()
                .orElse(0L);
    }
}
