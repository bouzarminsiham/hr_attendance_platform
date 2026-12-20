package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.dto.request.DemandeCorrectionRequestDTO;
import com.example.attendance_service.dto.response.DemandeCorrectionResponseDTO;
import com.example.attendance_service.entity.DemandeCorrection;
import com.example.attendance_service.entity.Pointage;
import com.example.attendance_service.entity.StatutCorrection;
import com.example.attendance_service.entity.TypeJour;
import com.example.attendance_service.exception.*;
import com.example.attendance_service.mapper.CorrectionMapper;
import com.example.attendance_service.repository.DemandeCorrectionRepository;
import com.example.attendance_service.repository.PointageRepository;
import com.example.attendance_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * L'employé demande la correction d'un pointage oublié ou erroné ; son manager direct (ou un ADMINISTRATEUR)
 * décide. Aucune correction n'est possible après le dernier jour du mois (paie) : les demandes encore en
 * attente à ce moment passent en EXPIREE.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CorrectionService {

    private final DemandeCorrectionRepository demandeRepository;
    private final PointageRepository pointageRepository;
    private final CorrectionMapper mapper;
    private final PointageCalculService calcul;
    private final TypeJourService typeJourService;
    private final ClotureService clotureService;
    private final EmployeServiceClient employeClient;
    private final AccesService accesService;
    private final CurrentUser currentUser;
    private final Clock clock;

    public DemandeCorrectionResponseDTO creer(DemandeCorrectionRequestDTO dto) {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        if (dto.getDateConcernee().isAfter(LocalDate.now(clock))) {
            throw new BadRequestException("La date concernée ne peut pas être dans le futur");
        }
        verifierMoisOuvert(dto.getDateConcernee());
        if (dto.getHeureArriveeProposee() == null && dto.getHeureDepartProposee() == null) {
            throw new BadRequestException("Proposez au moins une heure d'arrivée ou de départ");
        }

        EmployeInterne employe = employeClient.getEmploye(moi);
        trouverCreneau(profilOuErreur(employe), dto.getCreneauId()); // le créneau doit appartenir à son profil

        DemandeCorrection demande = DemandeCorrection.builder()
                .employeId(moi)
                .managerId(employe.managerId())
                .dateConcernee(dto.getDateConcernee())
                .creneauId(dto.getCreneauId())
                .heureArriveeProposee(dto.getHeureArriveeProposee())
                .heureDepartProposee(dto.getHeureDepartProposee())
                .motif(dto.getMotif().trim())
                .build();
        return mapper.toResponseDTO(demandeRepository.save(demande));
    }

    @Transactional(readOnly = true)
    public List<DemandeCorrectionResponseDTO> getMesDemandes() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return demandeRepository.findByEmployeIdOrderByDateCreationDesc(moi).stream().map(mapper::toResponseDTO).toList();
    }

    /** MANAGER : les demandes de son équipe directe. ADMINISTRATEUR : toutes. */
    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public List<DemandeCorrectionResponseDTO> getEnAttente() {
        List<DemandeCorrection> liste;
        if (currentUser.hasAnyRole("ADMINISTRATEUR")) {
            liste = demandeRepository.findByStatut(StatutCorrection.EN_ATTENTE);
        } else {
            Long moi = currentUser.employeId();
            if (moi == null) {
                throw new AucuneFicheEmployeException();
            }
            liste = demandeRepository.findByStatutAndManagerId(StatutCorrection.EN_ATTENTE, moi);
        }
        return liste.stream().map(mapper::toResponseDTO).toList();
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    public DemandeCorrectionResponseDTO valider(Long id) {
        DemandeCorrection demande = trouver(id);
        accesService.verifierDecideur(demande.getEmployeId(), demande.getManagerId());
        exigerEnAttente(demande);
        verifierMoisOuvert(demande.getDateConcernee());

        EmployeInterne employe = employeClient.getEmploye(demande.getEmployeId());
        ProfilInfo profil = profilOuErreur(employe);
        CreneauInfo creneau = trouverCreneau(profil, demande.getCreneauId());
        TypeJour type = typeJourService.categorie(profil, demande.getDateConcernee());

        Pointage pointage = pointageRepository
                .findByEmployeIdAndDatePointageAndCreneauId(demande.getEmployeId(), demande.getDateConcernee(), demande.getCreneauId())
                .orElseGet(() -> Pointage.builder()
                        .employeId(demande.getEmployeId())
                        .managerId(employe.managerId())
                        .datePointage(demande.getDateConcernee())
                        .creneauId(creneau.idCreneau())
                        .creneauDebut(creneau.heureDebut())
                        .creneauFin(creneau.heureFin())
                        .build());

        if (demande.getHeureArriveeProposee() != null) {
            pointage.setHeureArrivee(demande.getHeureArriveeProposee());
        }
        if (demande.getHeureDepartProposee() != null) {
            pointage.setHeureDepart(demande.getHeureDepartProposee());
        }
        if (pointage.getHeureArrivee() == null) {
            throw new ConflictException("Aucune heure d'arrivée connue pour ce créneau : la correction doit en proposer une");
        }
        calcul.calculerArrivee(pointage, type);
        if (pointage.getHeureDepart() != null) {
            calcul.calculerDepart(pointage, profil.creneauxTries(), type);
        }
        pointageRepository.save(pointage);

        demande.setStatut(StatutCorrection.VALIDEE);
        demandeRepository.save(demande);
        clotureService.calculerJour(employe, demande.getDateConcernee());
        return mapper.toResponseDTO(demande);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    public DemandeCorrectionResponseDTO refuser(Long id, String motif) {
        DemandeCorrection demande = trouver(id);
        accesService.verifierDecideur(demande.getEmployeId(), demande.getManagerId());
        exigerEnAttente(demande);

        demande.setStatut(StatutCorrection.REFUSEE);
        demande.setMotifRefus(motif.trim());
        return mapper.toResponseDTO(demandeRepository.save(demande));
    }

    /** Appelée chaque nuit : les demandes en attente d'un mois désormais verrouillé expirent. */
    public int expirerCorrectionsVerrouillees() {
        LocalDate premierDuMois = YearMonth.now(clock).atDay(1);
        List<DemandeCorrection> aExpirer =
                demandeRepository.findByStatutAndDateConcerneeBefore(StatutCorrection.EN_ATTENTE, premierDuMois);
        aExpirer.forEach(d -> d.setStatut(StatutCorrection.EXPIREE));
        demandeRepository.saveAll(aExpirer);
        return aExpirer.size();
    }

    private void verifierMoisOuvert(LocalDate date) {
        if (!YearMonth.from(date).equals(YearMonth.now(clock))) {
            throw new ConflictException("Ce mois est verrouillé : aucune correction n'est possible après le dernier jour du mois");
        }
    }

    private void exigerEnAttente(DemandeCorrection d) {
        if (d.getStatut() != StatutCorrection.EN_ATTENTE) {
            throw new ConflictException("Cette demande a déjà été traitée");
        }
    }

    private DemandeCorrection trouver(Long id) {
        return demandeRepository.findById(id).orElseThrow(() -> new NotFoundException("Demande de correction introuvable : " + id));
    }

    private CreneauInfo trouverCreneau(ProfilInfo profil, Long creneauId) {
        return profil.creneauxTries().stream().filter(c -> c.idCreneau().equals(creneauId)).findFirst()
                .orElseThrow(() -> new BadRequestException("Ce créneau n'appartient pas au profil horaire de l'employé"));
    }

    private ProfilInfo profilOuErreur(EmployeInterne employe) {
        if (employe.profil() == null) {
            throw new ConflictException("Aucun profil horaire n'est affecté à cet employé");
        }
        return employe.profil();
    }
}
