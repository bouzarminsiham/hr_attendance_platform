package com.example.employes_service.service;

import com.example.employes_service.dto.request.ProfilRequestDTO;
import com.example.employes_service.dto.response.ProfilResponseDTO;
import com.example.employes_service.entity.Creneau;
import com.example.employes_service.entity.Profil;
import com.example.employes_service.exception.BadRequestException;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.exception.NotFoundException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.CreneauRepository;
import com.example.employes_service.repository.EmployeRepository;
import com.example.employes_service.repository.ProfilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class ProfilService {

    private final ProfilRepository profilRepository;
    private final CreneauRepository creneauRepository;
    private final EmployeRepository employeRepository;
    private final ReferenceMapper mapper;

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    @Transactional(readOnly = true)
    public List<ProfilResponseDTO> getAll() {
        return profilRepository.findAll().stream().map(mapper::profil).toList();
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ProfilResponseDTO create(ProfilRequestDTO dto) {
        String nom = dto.getNom().trim();
        if (profilRepository.existsByNomIgnoreCase(nom)) {
            throw new ConflictException("Le profil « " + nom + " » existe déjà");
        }
        Set<Creneau> creneaux = chargerCreneaux(dto.getCreneauIds());
        Profil profil = Profil.builder()
                .nom(nom)
                .joursTravailles(new HashSet<>(dto.getJoursTravailles()))
                .creneaux(creneaux)
                .build();
        return mapper.profil(profilRepository.save(profil));
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ProfilResponseDTO update(Long id, ProfilRequestDTO dto) {
        Profil profil = trouver(id);
        String nom = dto.getNom().trim();
        if (profilRepository.existsByNomIgnoreCaseAndIdProfilNot(nom, id)) {
            throw new ConflictException("Le profil « " + nom + " » existe déjà");
        }
        profil.setNom(nom);
        profil.setJoursTravailles(new HashSet<>(dto.getJoursTravailles()));
        profil.setCreneaux(chargerCreneaux(dto.getCreneauIds()));
        return mapper.profil(profil);
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void delete(Long id) {
        Profil profil = trouver(id);
        if (employeRepository.existsByProfil_IdProfil(id)) {
            throw new ConflictException("Ce profil est affecté à des employés : impossible de le supprimer");
        }
        profilRepository.delete(profil);
    }

    private Profil trouver(Long id) {
        return profilRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Profil introuvable : " + id));
    }

    // les créneaux d'un profil doivent exister et ne pas se chevaucher
    private Set<Creneau> chargerCreneaux(Set<Long> ids) {
        List<Creneau> trouves = creneauRepository.findAllById(ids);
        if (trouves.size() != ids.size()) {
            throw new NotFoundException("Un ou plusieurs créneaux sont introuvables");
        }
        List<Creneau> tries = trouves.stream().sorted(Comparator.comparing(Creneau::getHeureDebut)).toList();
        for (int i = 1; i < tries.size(); i++) {
            if (tries.get(i).getHeureDebut().isBefore(tries.get(i - 1).getHeureFin())) {
                throw new BadRequestException("Les créneaux d'un profil ne doivent pas se chevaucher");
            }
        }
        return new HashSet<>(trouves);
    }
}
