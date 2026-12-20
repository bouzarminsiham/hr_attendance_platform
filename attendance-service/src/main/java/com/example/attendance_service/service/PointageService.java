package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.dto.PointageResponseDTO;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.*;
import com.example.attendance_service.mapper.PointageMapper;
import com.example.attendance_service.repository.PointageRepository;
import com.example.attendance_service.repository.SessionQrRepository;
import com.example.attendance_service.security.CurrentUser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Règle de scan : s'il existe une arrivée sans départ aujourd'hui, le scan est un départ ;
 * sinon c'est une arrivée, sur le créneau libre dont le début est le plus proche.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PointageService {

    private static final int DUREE_VALIDITE_QR_SECONDES = 10;

    private final PointageRepository pointageRepository;
    private final SessionQrRepository sessionQrRepository;
    private final PointageMapper mapper;
    private final PointageCalculService calcul;
    private final TypeJourService typeJourService;
    private final ClotureService clotureService;
    private final EmployeServiceClient employeClient;
    private final AccesService accesService;
    private final CurrentUser currentUser;
    private final Clock clock;

    // ---------- pointer ----------

    public PointageResponseDTO arriver() {
        Long moi = employeId();
        if (pointageOuvert(moi).isPresent()) {
            throw new ConflictException("Une arrivée est déjà enregistrée sans départ");
        }
        return mapper.toResponseDTO(enregistrerArrivee(moi));
    }

    public PointageResponseDTO partir() {
        Long moi = employeId();
        Pointage ouvert = pointageOuvert(moi)
                .orElseThrow(() -> new NotFoundException("Aucune arrivée en cours : pointez d'abord votre arrivée"));
        return mapper.toResponseDTO(enregistrerDepart(ouvert));
    }

    public PointageResponseDTO scanner(String jeton) {
        Long moi = employeId();
        consommerJeton(jeton);
        Optional<Pointage> ouvert = pointageOuvert(moi);
        Pointage resultat = ouvert.isPresent() ? enregistrerDepart(ouvert.get()) : enregistrerArrivee(moi);
        return mapper.toResponseDTO(resultat);
    }

    private Pointage enregistrerArrivee(Long employeId) {
        LocalDate aujourdhui = LocalDate.now(clock);
        LocalTime maintenant = LocalTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        EmployeInterne employe = employeClient.getEmploye(employeId);
        if (!employe.actif()) {
            throw new ConflictException("Votre fiche employé est désactivée");
        }
        ProfilInfo profil = profilOuErreur(employe);

        Set<Long> utilises = pointageRepository.findByEmployeIdAndDatePointage(employeId, aujourdhui).stream()
                .map(Pointage::getCreneauId).collect(Collectors.toSet());
        List<CreneauInfo> libres = profil.creneauxTries().stream()
                .filter(c -> !utilises.contains(c.idCreneau())).toList();
        if (libres.isEmpty()) {
            throw new ConflictException("Tous les créneaux de la journée ont déjà été pointés");
        }
        CreneauInfo creneau = calcul.creneauLePlusProche(libres, maintenant);

        Pointage p = Pointage.builder()
                .employeId(employeId)
                .managerId(employe.managerId())
                .datePointage(aujourdhui)
                .creneauId(creneau.idCreneau())
                .creneauDebut(creneau.heureDebut())
                .creneauFin(creneau.heureFin())
                .heureArrivee(maintenant)
                .build();
        calcul.calculerArrivee(p, typeJourService.categorie(profil, aujourdhui));
        return pointageRepository.save(p);
    }

    private Pointage enregistrerDepart(Pointage p) {
        EmployeInterne employe = employeClient.getEmploye(p.getEmployeId());
        ProfilInfo profil = profilOuErreur(employe);
        p.setHeureDepart(LocalTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        calcul.calculerDepart(p, profil.creneauxTries(), typeJourService.categorie(profil, p.getDatePointage()));
        return pointageRepository.save(p);
    }

    private Optional<Pointage> pointageOuvert(Long employeId) {
        return pointageRepository.findFirstByEmployeIdAndDatePointageAndHeureDepartIsNullOrderByHeureArriveeAsc(
                employeId, LocalDate.now(clock));
    }

    // ---------- consultation ----------

    @Transactional(readOnly = true)
    public List<PointageResponseDTO> getMesPointagesDuJour() {
        return pointageRepository.findByEmployeIdAndDatePointage(employeId(), LocalDate.now(clock)).stream()
                .map(mapper::toResponseDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<PointageResponseDTO> getPointagesEmploye(Long employeId) {
        accesService.verifierAccesEmploye(employeId);
        return pointageRepository.findByEmployeIdOrderByDatePointageDescHeureArriveeDesc(employeId).stream()
                .map(mapper::toResponseDTO).toList();
    }

    @Transactional(readOnly = true)
    public PointageResponseDTO getPointage(Long id) {
        Pointage p = trouver(id);
        accesService.verifierAccesEmploye(p.getEmployeId());
        return mapper.toResponseDTO(p);
    }

    @PreAuthorize("hasAnyRole('RH','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public List<PointageResponseDTO> getAllPointages() {
        return pointageRepository.findAll().stream().map(mapper::toResponseDTO).toList();
    }

    @PreAuthorize("hasAnyRole('RH','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public List<PointageResponseDTO> getAllRetards() {
        return pointageRepository.findByStatus(StatusPointage.RETARD).stream().map(mapper::toResponseDTO).toList();
    }

    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void supprimerPointage(Long id) {
        Pointage p = trouver(id);
        pointageRepository.delete(p);
        pointageRepository.flush();
        clotureService.calculerEtEnregistrer(p.getEmployeId(), p.getDatePointage());
    }

    // ---------- heures supplémentaires (manager direct ou ADMINISTRATEUR) ----------

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    @Transactional(readOnly = true)
    public List<PointageResponseDTO> getHeuresSupEnAttente() {
        List<Pointage> liste;
        if (currentUser.hasAnyRole("ADMINISTRATEUR")) {
            liste = pointageRepository.findByStatutHeuresSup(StatutValidationHeuresSup.EN_ATTENTE);
        } else {
            Long moi = currentUser.employeId();
            if (moi == null) {
                throw new AucuneFicheEmployeException();
            }
            liste = pointageRepository.findByStatutHeuresSupAndManagerId(StatutValidationHeuresSup.EN_ATTENTE, moi);
        }
        return liste.stream().map(mapper::toResponseDTO).toList();
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    public PointageResponseDTO validerHeuresSup(Long id) {
        Pointage p = trouver(id);
        accesService.verifierDecideur(p.getEmployeId(), p.getManagerId());
        exigerEnAttente(p);

        EmployeInterne employe = employeClient.getEmploye(p.getEmployeId());
        TypeJour type = typeJourService.categorie(profilOuErreur(employe), p.getDatePointage());
        p.setDureeHeuresSupMajoree(Duration.ofNanos((long) (p.getDureeHeuresSup().toNanos() * type.facteur())));
        p.setStatutHeuresSup(StatutValidationHeuresSup.VALIDEE);
        Pointage sauvegarde = pointageRepository.save(p);
        clotureService.calculerJour(employe, p.getDatePointage());
        return mapper.toResponseDTO(sauvegarde);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMINISTRATEUR')")
    public PointageResponseDTO refuserHeuresSup(Long id, String motif) {
        Pointage p = trouver(id);
        accesService.verifierDecideur(p.getEmployeId(), p.getManagerId());
        exigerEnAttente(p);

        p.setStatutHeuresSup(StatutValidationHeuresSup.REFUSEE);
        p.setMotifRefusHeuresSup(motif.trim());
        Pointage sauvegarde = pointageRepository.save(p);
        clotureService.calculerEtEnregistrer(p.getEmployeId(), p.getDatePointage());
        return mapper.toResponseDTO(sauvegarde);
    }

    private void exigerEnAttente(Pointage p) {
        if (p.getStatutHeuresSup() != StatutValidationHeuresSup.EN_ATTENTE) {
            throw new ConflictException("Aucune heure supplémentaire en attente pour ce pointage");
        }
    }

    // ---------- QR code ----------

    public byte[] genererQrCode() {
        String jeton = UUID.randomUUID().toString();
        sessionQrRepository.save(SessionQr.builder()
                .jeton(jeton)
                .dateExpiration(LocalDateTime.now(clock).plusSeconds(DUREE_VALIDITE_QR_SECONDES))
                .utilise(false)
                .build());
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(jeton, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erreur de génération du QR code", e);
        }
    }

    private void consommerJeton(String jeton) {
        SessionQr session = sessionQrRepository.findById(jeton)
                .orElseThrow(() -> new ConflictException("QR code invalide ou expiré"));
        if (session.isUtilise() || session.getDateExpiration().isBefore(LocalDateTime.now(clock))) {
            throw new ConflictException("QR code invalide ou expiré");
        }
        session.setUtilise(true);
        sessionQrRepository.save(session);
    }

    // ---------- utilitaires ----------

    private Pointage trouver(Long id) {
        return pointageRepository.findById(id).orElseThrow(() -> new NotFoundException("Pointage introuvable : " + id));
    }

    private Long employeId() {
        Long moi = currentUser.employeId();
        if (moi == null) {
            throw new AucuneFicheEmployeException();
        }
        return moi;
    }

    private ProfilInfo profilOuErreur(EmployeInterne employe) {
        if (employe.profil() == null) {
            throw new ConflictException("Aucun profil horaire n'est affecté à cet employé");
        }
        return employe.profil();
    }
}
