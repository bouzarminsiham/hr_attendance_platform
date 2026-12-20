package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.dto.PointageResponseDTO;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.ConflictException;
import com.example.attendance_service.exception.NotFoundException;
import com.example.attendance_service.mapper.PointageMapper;
import com.example.attendance_service.repository.JourFerieRepository;
import com.example.attendance_service.repository.PointageRepository;
import com.example.attendance_service.repository.SessionQrRepository;
import com.example.attendance_service.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class PointageServiceTest {

    @Mock private PointageRepository pointageRepository;
    @Mock private SessionQrRepository sessionQrRepository;
    @Mock private JourFerieRepository jourFerieRepository;
    @Mock private ClotureService clotureService;
    @Mock private EmployeServiceClient employeClient;
    @Mock private AccesService accesService;

    private final CurrentUser currentUser = new CurrentUser();
    private EmployeInterne employe;

    @BeforeEach
    void setUp() {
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

    // le vendredi 18 décembre 2026 à l'heure donnée (UTC)
    private PointageService serviceA(String heure) {
        Clock clock = Clock.fixed(Instant.parse("2026-12-18T" + heure + "Z"), ZoneId.of("UTC"));
        return new PointageService(pointageRepository, sessionQrRepository, new PointageMapper(),
                new PointageCalculService(15), new TypeJourService(jourFerieRepository), clotureService,
                employeClient, accesService, currentUser, clock);
    }

    private void loginAs(String role, Long employeId, Long userId) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "HS256").subject("u@test.com")
                .claim("role", role).claim("userId", userId);
        if (employeId != null) {
            b.claim("employeId", employeId);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(b.build(), List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private Pointage pointageOuvert() {
        return Pointage.builder().idPointage(9L).employeId(7L).managerId(3L).datePointage(LocalDate.of(2026, 12, 18))
                .creneauId(1L).creneauDebut(LocalTime.of(8, 0)).creneauFin(LocalTime.of(12, 0))
                .heureArrivee(LocalTime.of(8, 0)).build();
    }

    private void jetonValide() {
        when(sessionQrRepository.findById("jeton")).thenReturn(Optional.of(
                SessionQr.builder().jeton("jeton").dateExpiration(LocalDateTime.of(2026, 12, 18, 23, 0)).build()));
    }

    // ---------- règle de scan ----------

    @Test
    void scanner_sansArriveeOuverte_enregistreUneArriveeSurLeCreneauLePlusProche() {
        loginAs("EMPLOYE", 7L, 70L);
        jetonValide();
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(pointageRepository.save(any(Pointage.class))).thenAnswer(i -> i.getArgument(0));

        PointageResponseDTO dto = serviceA("08:05:00").scanner("jeton");

        assertThat(dto.getCreneauId()).isEqualTo(1L);
        assertThat(dto.getHeureArrivee()).isEqualTo(LocalTime.of(8, 5));
        assertThat(dto.getHeureDepart()).isNull();
        assertThat(dto.getStatus()).isEqualTo(StatusPointage.RETARD);
    }

    @Test
    void scanner_avecArriveeOuverte_enregistreLeDepart_memeProcheDuCreneauSuivant() {
        loginAs("EMPLOYE", 7L, 70L);
        jetonValide();
        when(pointageRepository.findFirstByEmployeIdAndDatePointageAndHeureDepartIsNullOrderByHeureArriveeAsc(
                7L, LocalDate.of(2026, 12, 18))).thenReturn(Optional.of(pointageOuvert()));
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(pointageRepository.save(any(Pointage.class))).thenAnswer(i -> i.getArgument(0));

        // 13:30 est plus proche du début du créneau de l'après-midi, mais une arrivée est ouverte : c'est un départ
        PointageResponseDTO dto = serviceA("13:30:00").scanner("jeton");

        assertThat(dto.getHeureDepart()).isEqualTo(LocalTime.of(13, 30));
        assertThat(dto.getCreneauId()).isEqualTo(1L);
    }

    @Test
    void scanner_jetonExpire_estRefuse() {
        loginAs("EMPLOYE", 7L, 70L);
        when(sessionQrRepository.findById("jeton")).thenReturn(Optional.of(
                SessionQr.builder().jeton("jeton").dateExpiration(LocalDateTime.of(2026, 12, 18, 7, 0)).build()));

        assertThatThrownBy(() -> serviceA("08:05:00").scanner("jeton")).isInstanceOf(ConflictException.class);
        verify(pointageRepository, never()).save(any());
    }

    @Test
    void arriver_alorsQuUneArriveeEstOuverte_estRefuse() {
        loginAs("EMPLOYE", 7L, 70L);
        when(pointageRepository.findFirstByEmployeIdAndDatePointageAndHeureDepartIsNullOrderByHeureArriveeAsc(
                7L, LocalDate.of(2026, 12, 18))).thenReturn(Optional.of(pointageOuvert()));

        assertThatThrownBy(() -> serviceA("09:00:00").arriver()).isInstanceOf(ConflictException.class);
    }

    @Test
    void arriver_quandTousLesCreneauxSontPointes_estRefuse() {
        loginAs("EMPLOYE", 7L, 70L);
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        Pointage matin = pointageOuvert();
        Pointage apresMidi = pointageOuvert();
        apresMidi.setCreneauId(2L);
        when(pointageRepository.findByEmployeIdAndDatePointage(7L, LocalDate.of(2026, 12, 18)))
                .thenReturn(List.of(matin, apresMidi));

        assertThatThrownBy(() -> serviceA("19:00:00").arriver()).isInstanceOf(ConflictException.class);
    }

    @Test
    void partir_sansArriveeOuverte_estRefuse() {
        loginAs("EMPLOYE", 7L, 70L);

        assertThatThrownBy(() -> serviceA("12:00:00").partir()).isInstanceOf(NotFoundException.class);
    }

    // ---------- heures supplémentaires ----------

    private Pointage pointageAvecHeuresSup() {
        Pointage p = pointageOuvert();
        p.setDatePointage(LocalDate.of(2026, 12, 17)); // jeudi
        p.setDureeHeuresSup(Duration.ofMinutes(90));
        p.setStatutHeuresSup(StatutValidationHeuresSup.EN_ATTENTE);
        return p;
    }

    @Test
    void validerHeuresSup_unJourNormal_appliquePlus25Pourcent() {
        loginAs("MANAGER", 3L, 30L);
        when(pointageRepository.findById(9L)).thenReturn(Optional.of(pointageAvecHeuresSup()));
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(pointageRepository.save(any(Pointage.class))).thenAnswer(i -> i.getArgument(0));

        PointageResponseDTO dto = serviceA("09:00:00").validerHeuresSup(9L);

        assertThat(dto.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.VALIDEE);
        assertThat(dto.getDureeHeuresSupMajoree()).isEqualTo(Duration.ofSeconds(6750)); // 90 min x 1,25
        verify(accesService).verifierDecideur(7L, 3L);
        verify(clotureService).calculerJour(employe, LocalDate.of(2026, 12, 17));
    }

    @Test
    void validerHeuresSup_unJourFerie_appliquePlus100Pourcent() {
        loginAs("MANAGER", 3L, 30L);
        LocalDate jeudi = LocalDate.of(2026, 12, 17);
        when(jourFerieRepository.findByDate(jeudi)).thenReturn(Optional.of(JourFerie.builder().date(jeudi).libelle("Test").build()));
        when(pointageRepository.findById(9L)).thenReturn(Optional.of(pointageAvecHeuresSup()));
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        when(pointageRepository.save(any(Pointage.class))).thenAnswer(i -> i.getArgument(0));

        PointageResponseDTO dto = serviceA("09:00:00").validerHeuresSup(9L);

        assertThat(dto.getDureeHeuresSupMajoree()).isEqualTo(Duration.ofMinutes(180)); // x 2
    }

    @Test
    void validerHeuresSup_deuxFois_estRefuse() {
        loginAs("MANAGER", 3L, 30L);
        Pointage p = pointageAvecHeuresSup();
        p.setStatutHeuresSup(StatutValidationHeuresSup.VALIDEE);
        when(pointageRepository.findById(9L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> serviceA("09:00:00").validerHeuresSup(9L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void refuserHeuresSup_memoriseLeMotif() {
        loginAs("MANAGER", 3L, 30L);
        when(pointageRepository.findById(9L)).thenReturn(Optional.of(pointageAvecHeuresSup()));
        when(pointageRepository.save(any(Pointage.class))).thenAnswer(i -> i.getArgument(0));

        PointageResponseDTO dto = serviceA("09:00:00").refuserHeuresSup(9L, " Non planifiées ");

        assertThat(dto.getStatutHeuresSup()).isEqualTo(StatutValidationHeuresSup.REFUSEE);
        assertThat(dto.getMotifRefusHeuresSup()).isEqualTo("Non planifiées");
    }
}
