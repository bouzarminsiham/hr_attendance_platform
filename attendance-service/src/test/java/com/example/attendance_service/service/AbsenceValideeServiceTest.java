package com.example.attendance_service.service;

import com.example.attendance_service.dto.request.AbsenceValideeRequestDTO;
import com.example.attendance_service.entity.AbsenceValidee;
import com.example.attendance_service.exception.BadRequestException;
import com.example.attendance_service.repository.AbsenceValideeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbsenceValideeServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T09:00:00Z"), ZoneId.of("UTC"));

    @Mock private AbsenceValideeRepository repository;
    @Mock private ClotureService clotureService;

    private AbsenceValideeService service() {
        return new AbsenceValideeService(repository, clotureService, CLOCK);
    }

    private AbsenceValideeRequestDTO requete(String debut, String fin) {
        AbsenceValideeRequestDTO dto = new AbsenceValideeRequestDTO();
        dto.setEmployeId(7L);
        dto.setDateDebut(LocalDate.parse(debut));
        dto.setDateFin(LocalDate.parse(fin));
        dto.setType("CONGE");
        dto.setValorisee(true);
        return dto;
    }

    @Test
    void publier_nouvelleAbsence_enregistreEtRecalculeLaPeriode() {
        service().publier(5L, requete("2026-12-10", "2026-12-12"));

        verify(repository).save(any(AbsenceValidee.class));
        verify(clotureService).recalculerPeriode(7L, LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-12"));
    }

    @Test
    void publier_datesModifiees_recalculeLAncienneEtLaNouvellePeriode() {
        AbsenceValidee existante = AbsenceValidee.builder().demandeId(5L).employeId(7L)
                .dateDebut(LocalDate.parse("2026-12-08")).dateFin(LocalDate.parse("2026-12-10"))
                .type("CONGE").valorisee(true).build();
        when(repository.findById(5L)).thenReturn(Optional.of(existante));

        service().publier(5L, requete("2026-12-09", "2026-12-14"));

        assertThat(existante.getDateFin()).isEqualTo(LocalDate.parse("2026-12-14"));
        verify(clotureService).recalculerPeriode(7L, LocalDate.parse("2026-12-08"), LocalDate.parse("2026-12-14"));
    }

    @Test
    void publier_datesIncoherentes_estRefuse() {
        assertThatThrownBy(() -> service().publier(5L, requete("2026-12-12", "2026-12-10")))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(clotureService);
    }

    @Test
    void annuler_marqueAnnuleeEtRecalcule() {
        AbsenceValidee existante = AbsenceValidee.builder().demandeId(5L).employeId(7L)
                .dateDebut(LocalDate.parse("2026-12-10")).dateFin(LocalDate.parse("2026-12-12"))
                .type("CONGE").valorisee(true).build();
        when(repository.findById(5L)).thenReturn(Optional.of(existante));

        service().annuler(5L);

        assertThat(existante.isAnnulee()).isTrue();
        verify(clotureService).recalculerPeriode(7L, LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-12"));
    }

    @Test
    void annuler_absenceInconnue_neFaitRien() {
        service().annuler(99L);

        verifyNoInteractions(clotureService);
    }

    @Test
    void annuler_deuxFois_estIdempotent() {
        AbsenceValidee deja = AbsenceValidee.builder().demandeId(5L).employeId(7L)
                .dateDebut(LocalDate.parse("2026-12-10")).dateFin(LocalDate.parse("2026-12-12"))
                .type("CONGE").valorisee(true).annulee(true).build();
        when(repository.findById(5L)).thenReturn(Optional.of(deja));

        service().annuler(5L);

        verifyNoInteractions(clotureService);
    }
}
