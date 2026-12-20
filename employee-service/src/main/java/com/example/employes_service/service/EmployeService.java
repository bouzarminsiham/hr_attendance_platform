package com.example.employes_service.service;

import com.example.employes_service.client.AuthServiceClient;
import com.example.employes_service.dto.RoleUtilisateur;
import com.example.employes_service.dto.request.AffectationRequestDTO;
import com.example.employes_service.dto.request.CreateEmployeRequestDTO;
import com.example.employes_service.dto.request.UpdateEmployeRequestDTO;
import com.example.employes_service.dto.response.EmployeInterneDTO;
import com.example.employes_service.dto.response.EmployeResponseDTO;
import com.example.employes_service.dto.response.ProfilResponseDTO;
import com.example.employes_service.entity.Departement;
import com.example.employes_service.entity.Employe;
import com.example.employes_service.entity.Poste;
import com.example.employes_service.entity.Profil;
import com.example.employes_service.exception.*;
import com.example.employes_service.mapper.EmployeMapper;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.*;
import com.example.employes_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Droits : ADMINISTRATEUR et RH gèrent tous les employés ; un MANAGER ne voit que son équipe (vue réduite) ;
 * un EMPLOYE ne voit que sa fiche.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class EmployeService {

    private final EmployeRepository employeRepository;
    private final DepartementRepository departementRepository;
    private final PosteRepository posteRepository;
    private final ProfilRepository profilRepository;
    private final EmployeMapper employeMapper;
    private final ReferenceMapper referenceMapper;
    private final AuthServiceClient authServiceClient;
    private final CurrentUser currentUser;

    // ---------- création ----------

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public EmployeResponseDTO create(CreateEmployeRequestDTO dto) {
        if (dto.getRole() == RoleUtilisateur.ADMINISTRATEUR) {
            throw new ForbiddenException(
                    "Un compte ADMINISTRATEUR n'est pas lié à un employé : il se crée dans auth-service");
        }
        if (employeRepository.existsByMatricule(dto.getMatricule())) {
            throw new ConflictException("Le matricule " + dto.getMatricule() + " existe déjà");
        }
        if (employeRepository.existsByCin(dto.getCin())) {
            throw new ConflictException("Le CIN " + dto.getCin() + " existe déjà");
        }

        Employe employe = employeMapper.toEntity(dto);
        employe.setDepartement(trouverDepartementActif(dto.getDepartementId()));
        employe.setPoste(trouverPoste(dto.getPosteId()));
        employe.setProfil(trouverProfil(dto.getProfilId()));
        if (dto.getManagerId() != null) {
            employe.setManager(trouverManagerActif(dto.getManagerId()));
        }
        employe.setActif(true);

        Employe sauvegarde = employeRepository.save(employe);

        // Si la création du compte échoue (exception), la transaction annule l'enregistrement de l'employé
        authServiceClient.creerCompte(dto.getEmail(), dto.getRole().name(), sauvegarde.getIdEmploye());

        return employeMapper.toResponseDTO(sauvegarde);
    }

    // ---------- lecture ----------

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH','MANAGER')")
    @Transactional(readOnly = true)
    public Page<EmployeResponseDTO> rechercher(Long departementId, Long posteId, Long managerId,
                                               Boolean actif, String q, Pageable pageable) {
        boolean equipeSeulement = !currentUser.hasAnyRole("ADMINISTRATEUR", "RH");
        if (equipeSeulement) {
            managerId = currentUser.employeId(); // un manager ne voit que son équipe
            if (managerId == null) {
                throw new AucuneFicheEmployeException();
            }
        }
        Page<Employe> page = employeRepository.findAll(
                EmployeSpecifications.filtre(departementId, posteId, managerId, actif, q), pageable);
        return page.map(e -> equipeSeulement ? employeMapper.toVueReduite(e) : employeMapper.toResponseDTO(e));
    }

    @Transactional(readOnly = true)
    public EmployeResponseDTO getById(Long id) {
        Employe employe = trouver(id);
        if (currentUser.hasAnyRole("ADMINISTRATEUR", "RH")) {
            return employeMapper.toResponseDTO(employe);
        }
        Long moi = currentUser.employeId();
        if (moi != null && moi.equals(id)) {
            return employeMapper.toResponseDTO(employe);
        }
        if (currentUser.hasAnyRole("MANAGER") && moi != null
                && employe.getManager() != null && moi.equals(employe.getManager().getIdEmploye())) {
            return employeMapper.toVueReduite(employe);
        }
        throw new ForbiddenException("Vous n'avez pas accès à cette fiche");
    }

    @Transactional(readOnly = true)
    public EmployeResponseDTO getMonProfil() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return employeMapper.toResponseDTO(trouver(moi));
    }

    /** Profil horaire (jours travaillés + créneaux) de l'employé connecté, pour le formulaire de correction de pointage. */
    @Transactional(readOnly = true)
    public ProfilResponseDTO getMonProfilHoraire() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        Profil profil = trouver(moi).getProfil();
        if (profil == null) {
            throw new NotFoundException("Aucun profil horaire n'est affecté à votre fiche");
        }
        return referenceMapper.profil(profil);
    }

    // ---------- modification ----------

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public EmployeResponseDTO update(Long id, UpdateEmployeRequestDTO dto) {
        Employe employe = trouver(id);
        // le matricule ne se modifie jamais
        if (dto.getLastName() != null) {
            employe.setLastName(dto.getLastName());
        }
        if (dto.getFirstName() != null) {
            employe.setFirstName(dto.getFirstName());
        }
        if (dto.getBirthDate() != null) {
            employe.setBirthDate(dto.getBirthDate());
        }
        if (dto.getDateEmbauche() != null) {
            employe.setDateEmbauche(dto.getDateEmbauche());
        }
        if (dto.getCin() != null && !dto.getCin().equals(employe.getCin())) {
            if (employeRepository.existsByCinAndIdEmployeNot(dto.getCin(), id)) {
                throw new ConflictException("Le CIN " + dto.getCin() + " existe déjà");
            }
            employe.setCin(dto.getCin());
        }
        return employeMapper.toResponseDTO(employe);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public EmployeResponseDTO affecter(Long id, AffectationRequestDTO dto) {
        if (dto.getManagerId() != null && Boolean.TRUE.equals(dto.getRetirerManager())) {
            throw new BadRequestException("managerId et retirerManager ne peuvent pas être utilisés ensemble");
        }
        Employe employe = trouver(id);

        if (dto.getDepartementId() != null) {
            employe.setDepartement(trouverDepartementActif(dto.getDepartementId()));
        }
        if (dto.getPosteId() != null) {
            employe.setPoste(trouverPoste(dto.getPosteId()));
        }
        if (dto.getProfilId() != null) {
            employe.setProfil(trouverProfil(dto.getProfilId()));
        }
        if (Boolean.TRUE.equals(dto.getRetirerManager())) {
            employe.setManager(null);
        } else if (dto.getManagerId() != null) {
            employe.setManager(verifierNouveauManager(employe, dto.getManagerId()));
        }
        return employeMapper.toResponseDTO(employe);
    }

    // ---------- activation / désactivation (seul endroit où le cycle de vie d'un compte employé est décidé) ----------

    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','RH')")
    public EmployeResponseDTO changerStatut(Long id, boolean actif) {
        Employe employe = trouver(id);
        if (!actif) {
            if (id.equals(currentUser.employeId())) {
                throw new ConflictException("Vous ne pouvez pas désactiver votre propre fiche");
            }
            if (employeRepository.existsByManager_IdEmployeAndActifTrue(id)) {
                throw new ConflictException(
                        "Cet employé est manager d'employés actifs : réaffectez-les avant de le désactiver");
            }
        }
        employe.setActif(actif);

        // Si le compte ne peut pas être mis à jour, la transaction annule le changement ci-dessus
        authServiceClient.changerStatut(id, actif);

        return employeMapper.toResponseDTO(employe);
    }

    // ---------- appels internes (autres services) ----------

    @Transactional(readOnly = true)
    public EmployeInterneDTO getInfoInterne(Long id) {
        Employe e = trouver(id);
        EmployeInterneDTO dto = new EmployeInterneDTO();
        dto.setIdEmploye(e.getIdEmploye());
        dto.setActif(e.isActif());
        if (e.getManager() != null) {
            dto.setManagerId(e.getManager().getIdEmploye());
        }
        if (e.getDepartement() != null) {
            dto.setDepartementId(e.getDepartement().getIdDepartement());
        }
        if (e.getProfil() != null) {
            dto.setProfil(referenceMapper.profil(e.getProfil()));
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public java.util.List<Long> listerIdsActifs() {
        return employeRepository.findIdsActifs();
    }

    // ---------- utilitaires ----------

    private Employe trouver(Long id) {
        return employeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Employé introuvable : " + id));
    }

    private Departement trouverDepartementActif(Long id) {
        Departement d = departementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Département introuvable : " + id));
        if (!d.isActif()) {
            throw new ConflictException("Le département « " + d.getDepartementName() + " » est désactivé");
        }
        return d;
    }

    private Poste trouverPoste(Long id) {
        return posteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Poste introuvable : " + id));
    }

    private Profil trouverProfil(Long id) {
        return profilRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Profil introuvable : " + id));
    }

    private Employe trouverManagerActif(Long id) {
        Employe manager = trouver(id);
        if (!manager.isActif()) {
            throw new ConflictException("Le manager désigné est désactivé");
        }
        return manager;
    }

    // pas son propre manager, et aucun cycle sur toute la chaîne hiérarchique
    private Employe verifierNouveauManager(Employe employe, Long managerId) {
        if (employe.getIdEmploye().equals(managerId)) {
            throw new BadRequestException("Un employé ne peut pas être son propre manager");
        }
        Employe manager = trouverManagerActif(managerId);
        for (Employe m = manager; m != null; m = m.getManager()) {
            if (m.getIdEmploye().equals(employe.getIdEmploye())) {
                throw new ConflictException("Ce lien créerait un cycle manager/subordonné");
            }
        }
        return manager;
    }
}
