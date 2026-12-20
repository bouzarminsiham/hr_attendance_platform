package com.example.leave_service.service;

import com.example.leave_service.client.AttendanceClient;
import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.entity.TypeAbsence;
import com.example.leave_service.repository.DemandeAbsenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbsenceSyncServiceTest {

    @Mock private DemandeAbsenceRepository repository;
    @Mock private AttendanceClient attendanceClient;

    @InjectMocks
    private AbsenceSyncService syncService;

    private DemandeAbsence demande(StatutDemande statut, LocalDateTime valideeLe, boolean aJour) {
        return DemandeAbsence.builder().idDemande(1L).employeId(7L).type(TypeAbsence.CONGE)
                .dateDebut(LocalDate.of(2026, 12, 21)).dateFin(LocalDate.of(2026, 12, 22))
                .motif("x").statut(statut).valideeLe(valideeLe).pointageAJour(aJour).build();
    }

    @Test
    void validationTransmise_marqueLaDemandeAJour() {
        DemandeAbsence d = demande(StatutDemande.VALIDEE, LocalDateTime.now(), false);
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        syncService.synchroniser(1L);

        verify(attendanceClient).publier(d);
        assertThat(d.isPointageAJour()).isTrue();
    }

    @Test
    void echec_memoriseLErreurEtResteAReessayer() {
        DemandeAbsence d = demande(StatutDemande.VALIDEE, LocalDateTime.now(), false);
        when(repository.findById(1L)).thenReturn(Optional.of(d));
        doThrow(new RuntimeException("connexion refusée")).when(attendanceClient).publier(d);

        syncService.synchroniser(1L);

        assertThat(d.isPointageAJour()).isFalse();
        assertThat(d.getTentativesSync()).isEqualTo(1);
        assertThat(d.getDerniereErreurSync()).contains("connexion refusée");
    }

    @Test
    void annulationApresValidation_estTransmise() {
        DemandeAbsence d = demande(StatutDemande.ANNULEE, LocalDateTime.now().minusDays(1), false);
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        syncService.synchroniser(1L);

        verify(attendanceClient).annuler(1L);
        assertThat(d.isPointageAJour()).isTrue();
    }

    @Test
    void annulationSansValidationPrealable_neContactePasLePointage() {
        DemandeAbsence d = demande(StatutDemande.ANNULEE, null, false);
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        syncService.synchroniser(1L);

        verifyNoInteractions(attendanceClient);
        assertThat(d.isPointageAJour()).isTrue();
    }

    @Test
    void demandeDejaAJour_neFaitRien() {
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.VALIDEE, LocalDateTime.now(), true)));

        syncService.synchroniser(1L);

        verifyNoInteractions(attendanceClient);
    }
}
