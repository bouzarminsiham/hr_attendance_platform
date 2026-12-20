package com.example.attendance_service.service;

import com.example.attendance_service.client.CreneauInfo;
import com.example.attendance_service.client.EmployeInterne;
import com.example.attendance_service.client.EmployeServiceClient;
import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.entity.*;
import com.example.attendance_service.exception.ConflictException;
import com.example.attendance_service.repository.AbsenceValideeRepository;
import com.example.attendance_service.repository.JourClotureRepository;
import com.example.attendance_service.repository.JourFerieRepository;
import com.example.attendance_service.repository.PointageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClotureServiceTest {

    // "aujourd'hui" = vendredi 18 décembre 2026
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T09:00:00Z"), ZoneId.of("UTC"));
    private static final LocalDate JEUDI = LocalDate.of(2026, 12, 17);
    private static final LocalDate SAMEDI = LocalDate.of(2026, 12, 19);

    @Mock private PointageRepository pointageRepository;
    @Mock private AbsenceValideeRepository absenceRepository;
    @Mock private JourClotureRepository jourClotureRepository;
    @Mock private EmployeServiceClient employeClient;
    @Mock private JourFerieRepository jourFerieRepository;

    private ClotureService service;
    private EmployeInterne employe;

    @BeforeEach
    void setUp() {
        service = new ClotureService(pointageRepository, absenceRepository, jourClotureRepository, employeClient,
                new TypeJourService(jourFerieRepository), CLOCK);
        ProfilInfo profil = new ProfilInfo(1L, "Administratif",
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
                List.of(new CreneauInfo(1L, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new CreneauInfo(2L, LocalTime.of(14, 0), LocalTime.of(18, 0))));
        employe = new EmployeInterne(7L, true, 3L, 1L, profil);
    }

    private void sauvegardeRetourneLArgument() {
        when(jourClotureRepository.save(any(JourCloture.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void jourTravailleSansPointageNiAbsence_estUneAnomalie() {
        sauvegardeRetourneLArgument();

        JourCloture jour = service.calculerJour(employe, JEUDI);

        assertThat(jour.getStatut()).isEqualTo(StatutJour.ANOMALIE);
    }

    @Test
    void jourDeRepos_sansPointage_estNeutre() {
        sauvegardeRetourneLArgument();

        JourCloture jour = service.calculerJour(employe, SAMEDI);

        assertThat(jour.getStatut()).isEqualTo(StatutJour.REPOS);
        assertThat(jour.getDureeHeuresSup()).isEqualTo(Duration.ZERO);
    }

    @Test
    void jourFerie_sansPointage_estNeutre() {
        when(jourFerieRepository.findByDate(JEUDI)).thenReturn(Optional.of(JourFerie.builder().date(JEUDI).libelle("Test").build()));
        sauvegardeRetourneLArgument();

        assertThat(service.calculerJour(employe, JEUDI).getStatut()).isEqualTo(StatutJour.FERIE);
    }

    @Test
    void absenceValorisee_unJourTravaille_compteLaDureeAttendue() {
        when(absenceRepository.findActivesADate(7L, JEUDI)).thenReturn(List.of(AbsenceValidee.builder()
                .demandeId(5L).employeId(7L).dateDebut(JEUDI).dateFin(JEUDI).type("CONGE").valorisee(true).build()));
        sauvegardeRetourneLArgument();

        JourCloture jour = service.calculerJour(employe, JEUDI);

        assertThat(jour.getStatut()).isEqualTo(StatutJour.ABSENCE_VALORISEE);
        assertThat(jour.getDureeTravaillee()).isEqualTo(Duration.ofHours(8));
        assertThat(jour.getDemandeAbsenceId()).isEqualTo(5L);
    }

    @Test
    void absenceNonValorisee_estNeutre() {
        when(absenceRepository.findActivesADate(7L, JEUDI)).thenReturn(List.of(AbsenceValidee.builder()
                .demandeId(6L).employeId(7L).dateDebut(JEUDI).dateFin(JEUDI).type("ABSENCE_COURTE").valorisee(false).build()));
        sauvegardeRetourneLArgument();

        JourCloture jour = service.calculerJour(employe, JEUDI);

        assertThat(jour.getStatut()).isEqualTo(StatutJour.ABSENCE_NON_VALORISEE);
        assertThat(jour.getDureeTravaillee()).isEqualTo(Duration.ZERO);
    }

    @Test
    void absenceSurUnWeekend_nEstPasComptee() {
        when(absenceRepository.findActivesADate(7L, SAMEDI)).thenReturn(List.of(AbsenceValidee.builder()
                .demandeId(5L).employeId(7L).dateDebut(JEUDI).dateFin(SAMEDI.plusDays(1)).type("CONGE").valorisee(true).build()));
        sauvegardeRetourneLArgument();

        assertThat(service.calculerJour(employe, SAMEDI).getStatut()).isEqualTo(StatutJour.REPOS);
    }

    @Test
    void pointageIncomplet_estIrregulier() {
        when(pointageRepository.findByEmployeIdAndDatePointage(7L, JEUDI)).thenReturn(List.of(Pointage.builder()
                .idPointage(9L).employeId(7L).datePointage(JEUDI).creneauId(1L).creneauDebut(LocalTime.of(8, 0))
                .creneauFin(LocalTime.of(12, 0)).heureArrivee(LocalTime.of(8, 0)).build()));
        sauvegardeRetourneLArgument();

        assertThat(service.calculerJour(employe, JEUDI).getStatut()).isEqualTo(StatutJour.IRREGULIER);
    }

    @Test
    void sansProfil_leCalculEstRefuse() {
        EmployeInterne sansProfil = new EmployeInterne(8L, true, null, 1L, null);

        assertThatThrownBy(() -> service.calculerJour(sansProfil, JEUDI)).isInstanceOf(ConflictException.class);
    }

    @Test
    void recalculerPeriode_ignoreLesJoursAVenir() {
        when(employeClient.getEmploye(7L)).thenReturn(employe);
        sauvegardeRetourneLArgument();

        // du jeudi 17 au lundi 21 : seul le jeudi (la veille d'« aujourd'hui ») est recalculé
        service.recalculerPeriode(7L, JEUDI, LocalDate.of(2026, 12, 21));

        verify(jourClotureRepository, times(1)).save(any(JourCloture.class));
    }

    @Test
    void recalculerPeriode_toutDansLeFutur_neFaitRien() {
        service.recalculerPeriode(7L, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22));

        verifyNoInteractions(employeClient, jourClotureRepository);
    }
}
