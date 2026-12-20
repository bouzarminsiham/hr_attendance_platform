package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.dto.request.DemandeCorrectionRequestDTO;
import com.example.attendance_service.dto.response.DemandeCorrectionResponseDTO;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.BadRequestException;
import com.example.attendance_service.exception.ConflictException;
import com.example.attendance_service.mapper.CorrectionMapper;
import com.example.attendance_service.repository.DemandeCorrectionRepository;
import com.example.attendance_service.repository.JourFerieRepository;
import com.example.attendance_service.repository.PointageRepository;
import com.example.attendance_service.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CorrectionServiceTest {

    // "aujourd'hui" = vendredi 18 décembre 2026
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T09:00:00Z"), ZoneId.of("UTC"));
    private static final LocalDate JEUDI = LocalDate.of(2026, 12, 17);

    @Mock private DemandeCorrectionRepository demandeRepository;
    @Mock private PointageRepository pointageRepository;
    @Mock private JourFerieRepository jourFerieRepository;
    @Mock private ClotureService clotureService;
    @Mock private EmployeServiceClient employeClient;
    @Mock private AccesService accesService;

    private final CurrentUser currentUser = new CurrentUser();
    private CorrectionService service;
    private EmployeInterne employe;

    @BeforeEach
    void setUp() {
        service = new CorrectionService(demandeRepository, pointageRepository, new CorrectionMapper(),
                new PointageCalculService(15), new TypeJourService(jourFerieRepository), clotureService,
                employeClient, accesService, currentUser, CLOCK);
        ProfilInfo profil = new ProfilInfo(1L, "Administratif",
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
                List.of(new CreneauInfo(1L, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new CreneauInfo(2L, LocalTime.of(14, 0), LocalTime.of(18, 0))));
        employe = new EmployeInterne(7L, true, 3L, 1L, profil);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String role, Long employeId) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "HS256").subject("u@test.com").claim("role", role).claim("userId", 1L);
        if (employeId != null) {
            b.claim("employeId", employeId);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(b.build(), List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private DemandeCorrectionRequestDTO requete(LocalDate date, Long creneauId, LocalTime arrivee, LocalTime depart) {
        DemandeCorrectionRequestDTO dto = new DemandeCorrectionRequestDTO();
        dto.setDateConcernee(date);
        dto.setCreneauId(creneauId);
        dto.setHeureArriveeProposee(arrivee);
        dto.setHeureDepartProposee(depart);
        dto.setMotif("Oubli de pointage");
        return dto;
    }

    private DemandeCorrection demande(LocalDate date) {
        return DemandeCorrection.builder().idCorrection(1L).employeId(7L).managerId(3L).dateConcernee(date)
                .creneauId(1L).heureArriveeProposee(LocalTime.of(8, 0)).heureDepartProposee(LocalTime.of(12, 0))
                .motif("Oubli").build();
    }

    // ---------- création ----------

    @Test
    void creer_moisVerrouille_estRefuse() {
        loginAs("EMPLOYE", 7L);

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 11, 30), 1L, LocalTime.of(8, 0), null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void creer_dateFuture_estRefusee() {
        loginAs("EMPLOYE", 7L);

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 12, 19), 1L, LocalTime.of(8, 0), null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void creer_sansAucuneHeure_estRefuse() {
        loginAs("EMPLOYE", 7L);

        assertThatThrownBy(() -> service.creer(requete(JEUDI, 1L, null, null))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void creer_creneauHorsDuProfil_estRefuse() {
        loginAs("EMPLOYE", 7L);
        when(employeClient.getEmploye(7L)).thenReturn(employe);

        assertThatThrownBy(() -> service.creer(requete(JEUDI, 99L, LocalTime.of(8, 0), null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void creer_memoriseLeManagerDirect() {
        loginAs("EMPLOYE", 7L);
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(demandeRepository.save(any(DemandeCorrection.class))).thenAnswer(i -> i.getArgument(0));

        DemandeCorrectionResponseDTO dto = service.creer(requete(JEUDI, 1L, LocalTime.of(8, 0), LocalTime.of(12, 0)));

        assertThat(dto.getManagerId()).isEqualTo(3L);
        assertThat(dto.getStatut()).isEqualTo(StatutCorrection.EN_ATTENTE);
    }

    // ---------- décision ----------

    @Test
    void valider_creeLePointageCorrigeEtRecalculeLeJour() {
        loginAs("MANAGER", 3L);
        when(demandeRepository.findById(1L)).thenReturn(Optional.of(demande(JEUDI)));
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(demandeRepository.save(any(DemandeCorrection.class))).thenAnswer(i -> i.getArgument(0));

        DemandeCorrectionResponseDTO dto = service.valider(1L);

        assertThat(dto.getStatut()).isEqualTo(StatutCorrection.VALIDEE);
        ArgumentCaptor<Pointage> captor = ArgumentCaptor.forClass(Pointage.class);
        verify(pointageRepository).save(captor.capture());
        assertThat(captor.getValue().getHeureArrivee()).isEqualTo(LocalTime.of(8, 0));
        assertThat(captor.getValue().getDureeTravaillee()).isEqualTo(Duration.ofHours(4));
        verify(accesService).verifierDecideur(7L, 3L);
        verify(clotureService).calculerJour(employe, JEUDI);
    }

    @Test
    void valider_moisVerrouille_estRefuse() {
        loginAs("MANAGER", 3L);
        when(demandeRepository.findById(1L)).thenReturn(Optional.of(demande(LocalDate.of(2026, 11, 20))));

        assertThatThrownBy(() -> service.valider(1L)).isInstanceOf(ConflictException.class);
        verify(pointageRepository, never()).save(any());
    }

    @Test
    void valider_demandeDejaTraitee_estRefusee() {
        loginAs("MANAGER", 3L);
        DemandeCorrection d = demande(JEUDI);
        d.setStatut(StatutCorrection.REFUSEE);
        when(demandeRepository.findById(1L)).thenReturn(Optional.of(d));

        assertThatThrownBy(() -> service.valider(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void refuser_memoriseLeMotif() {
        loginAs("MANAGER", 3L);
        when(demandeRepository.findById(1L)).thenReturn(Optional.of(demande(JEUDI)));
        when(demandeRepository.save(any(DemandeCorrection.class))).thenAnswer(i -> i.getArgument(0));

        DemandeCorrectionResponseDTO dto = service.refuser(1L, " Heures incohérentes ");

        assertThat(dto.getStatut()).isEqualTo(StatutCorrection.REFUSEE);
        assertThat(dto.getMotifRefus()).isEqualTo("Heures incohérentes");
    }

    @Test
    void expirerCorrectionsVerrouillees_passeLesDemandesDuMoisPasseEnExpiree() {
        DemandeCorrection ancienne = demande(LocalDate.of(2026, 11, 20));
        when(demandeRepository.findByStatutAndDateConcerneeBefore(StatutCorrection.EN_ATTENTE, LocalDate.of(2026, 12, 1)))
                .thenReturn(List.of(ancienne));

        int n = service.expirerCorrectionsVerrouillees();

        assertThat(n).isEqualTo(1);
        assertThat(ancienne.getStatut()).isEqualTo(StatutCorrection.EXPIREE);
    }
}
