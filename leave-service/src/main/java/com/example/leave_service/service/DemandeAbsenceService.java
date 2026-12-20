package com.example.leave_service.service;

import com.example.leave_service.client.EmployeInfo;
import com.example.leave_service.client.EmployeServiceClient;
import com.example.leave_service.dto.DemandeRequestDTO;
import com.example.leave_service.dto.DemandeResponseDTO;
import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.exception.*;
import com.example.leave_service.mapper.DemandeMapper;
import com.example.leave_service.repository.DemandeAbsenceRepository;
import com.example.leave_service.repository.DemandeSpecifications;
import com.example.leave_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Circuit : Employé → Manager direct → RH. Sans manager, la demande va directement au RH.
 * Nul ne valide ou ne refuse sa propre demande. L'ADMINISTRATEUR peut agir à chaque étape.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DemandeAbsenceService {

    private static final Set<StatutDemande> ACTIVES =
            EnumSet.of(StatutDemande.EN_ATTENTE_MANAGER, StatutDemande.EN_ATTENTE_RH, StatutDemande.VALIDEE);

    private final DemandeAbsenceRepository repository;
    private final EmployeServiceClient employeClient;
    private final DemandeMapper mapper;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;

    // ---------- demande ----------

    public DemandeResponseDTO creer(DemandeRequestDTO dto) {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        if (dto.getDateFin().isBefore(dto.getDateDebut())) {
            throw new BadRequestException("La date de fin doit être égale ou postérieure à la date de début");
        }
        if (repository.existeChevauchement(moi, ACTIVES, dto.getDateDebut(), dto.getDateFin())) {
            throw new ConflictException("Une demande en cours ou validée couvre déjà tout ou partie de cette période");
        }

        EmployeInfo employe = employeClient.getEmploye(moi);
        if (!employe.actif()) {
            throw new ConflictException("Votre fiche employé est désactivée");
        }

        DemandeAbsence demande = DemandeAbsence.builder()
                .employeId(moi)
                .managerId(employe.managerId())
                .type(dto.getType())
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .motif(dto.getMotif().trim())
                .statut(employe.managerId() == null ? StatutDemande.EN_ATTENTE_RH : StatutDemande.EN_ATTENTE_MANAGER)
                .build();
        return mapper.toResponse(repository.save(demande));
    }

    // ---------- consultation ----------

    @Transactional(readOnly = true)
    public List<DemandeResponseDTO> mesDemandes() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return repository.findByEmployeIdOrderByDateCreationDesc(moi).stream().map(mapper::toResponse).toList();
    }

    /** MANAGER : les demandes de son équipe directe. ADMINISTRATEUR : toutes. */
    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public List<DemandeResponseDTO> enAttenteManager() {
        List<DemandeAbsence> liste;
        if (currentUser.hasAnyRole("ADMINISTRATEUR")) {
            liste = repository.findByStatutOrderByDateCreationAsc(StatutDemande.EN_ATTENTE_MANAGER);
        } else {
            Long moi = currentUser.employeId();
            if (moi == null) {
                throw new AucuneFicheEmployeException();
            }
            liste = repository.findByManagerIdAndStatutOrderByDateCreationAsc(moi, StatutDemande.EN_ATTENTE_MANAGER);
        }
        return liste.stream().map(mapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('RH','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public Page<DemandeResponseDTO> lister(StatutDemande statut, Long employeId, Pageable pageable) {
        return repository.findAll(DemandeSpecifications.filtre(statut, employeId), pageable).map(mapper::toResponse);
    }

    // ---------- décisions ----------

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    public DemandeResponseDTO approuverManager(Long id) {
        DemandeAbsence d = trouver(id);
        exigerStatut(d, StatutDemande.EN_ATTENTE_MANAGER, "n'est pas en attente de validation du manager");
        interdireSaPropreDemande(d);
        exigerManagerDirectOuAdmin(d);

        d.setStatut(StatutDemande.EN_ATTENTE_RH);
        d.setDecidePar(currentUser.userId());
        return mapper.toResponse(d);
    }

    @PreAuthorize("hasAnyRole('RH','ADMINISTRATEUR')")
    public DemandeResponseDTO approuverRh(Long id) {
        DemandeAbsence d = trouver(id);
        exigerStatut(d, StatutDemande.EN_ATTENTE_RH, "n'est pas en attente de validation du RH");
        interdireSaPropreDemande(d);

        d.setStatut(StatutDemande.VALIDEE);
        d.setValideeLe(LocalDateTime.now());
        d.setDecidePar(currentUser.userId());
        d.setPointageAJour(false);
        repository.save(d);
        events.publishEvent(new AbsenceAChangerEvent(d.getIdDemande())); // transmis au pointage après validation de la transaction
        return mapper.toResponse(d);
    }

    @PreAuthorize("hasAnyRole('MANAGER','RH','ADMINISTRATEUR')")
    public DemandeResponseDTO refuser(Long id, String motif) {
        DemandeAbsence d = trouver(id);
        interdireSaPropreDemande(d);

        if (d.getStatut() == StatutDemande.EN_ATTENTE_MANAGER) {
            exigerManagerDirectOuAdmin(d);
        } else if (d.getStatut() == StatutDemande.EN_ATTENTE_RH) {
            if (!currentUser.hasAnyRole("RH", "ADMINISTRATEUR")) {
                throw new ForbiddenException("Cette demande est en attente de validation du RH");
            }
        } else {
            throw new ConflictException("Cette demande n'est plus en attente de décision");
        }

        d.setStatut(StatutDemande.REFUSEE);
        d.setMotifDecision(motif.trim());
        d.setDecidePar(currentUser.userId());
        return mapper.toResponse(d);
    }

    /**
     * Le demandeur annule sa demande tant qu'elle est en attente. Une demande déjà validée ne peut
     * être annulée que par le RH ou l'ADMINISTRATEUR, et l'annulation est transmise au pointage.
     */
    public DemandeResponseDTO annuler(Long id, String motif) {
        DemandeAbsence d = trouver(id);
        boolean proprietaire = d.getEmployeId().equals(currentUser.employeId());
        boolean staff = currentUser.hasAnyRole("RH", "ADMINISTRATEUR");
        if (!proprietaire && !staff) {
            throw new ForbiddenException("Vous ne pouvez pas annuler cette demande");
        }

        boolean etaitValidee = d.getStatut() == StatutDemande.VALIDEE;
        if (etaitValidee && !staff) {
            throw new ForbiddenException("Une demande validée ne peut être annulée que par le RH");
        }
        if (d.getStatut() == StatutDemande.REFUSEE || d.getStatut() == StatutDemande.ANNULEE) {
            throw new ConflictException("Cette demande est déjà clôturée");
        }

        d.setStatut(StatutDemande.ANNULEE);
        d.setMotifDecision(motif == null || motif.isBlank() ? null : motif.trim());
        d.setDecidePar(currentUser.userId());
        if (etaitValidee) {
            d.setPointageAJour(false);
            repository.save(d);
            events.publishEvent(new AbsenceAChangerEvent(d.getIdDemande()));
        }
        return mapper.toResponse(d);
    }

    // ---------- utilitaires ----------

    private DemandeAbsence trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Demande introuvable : " + id));
    }

    private void exigerStatut(DemandeAbsence d, StatutDemande attendu, String message) {
        if (d.getStatut() != attendu) {
            throw new ConflictException("Cette demande " + message);
        }
    }

    private void interdireSaPropreDemande(DemandeAbsence d) {
        if (d.getEmployeId().equals(currentUser.employeId())) {
            throw new ForbiddenException("Vous ne pouvez pas décider de votre propre demande");
        }
    }

    private void exigerManagerDirectOuAdmin(DemandeAbsence d) {
        if (currentUser.hasAnyRole("ADMINISTRATEUR")) {
            return;
        }
        Long moi = currentUser.employeId();
        if (moi == null || !moi.equals(d.getManagerId())) {
            throw new ForbiddenException("Seul le manager direct de l'employé peut traiter cette demande");
        }
    }
}
