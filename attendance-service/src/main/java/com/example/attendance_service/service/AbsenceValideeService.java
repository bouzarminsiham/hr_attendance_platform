package com.example.attendance_service.service;

import com.example.attendance_service.dto.request.AbsenceValideeRequestDTO;
import com.example.attendance_service.entity.AbsenceValidee;
import com.example.attendance_service.exception.BadRequestException;
import com.example.attendance_service.repository.AbsenceValideeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Reçoit de leave-service les absences validées ou annulées (endpoints internes idempotents) et recalcule
 * les jours concernés. Une erreur annule tout : leave-service réessaiera.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AbsenceValideeService {

    private final AbsenceValideeRepository repository;
    private final ClotureService clotureService;
    private final Clock clock;

    public void publier(Long demandeId, AbsenceValideeRequestDTO dto) {
        if (dto.getDateFin().isBefore(dto.getDateDebut())) {
            throw new BadRequestException("La date de fin doit être égale ou postérieure à la date de début");
        }
        AbsenceValidee absence = repository.findById(demandeId).orElse(null);
        LocalDate debut = dto.getDateDebut();
        LocalDate fin = dto.getDateFin();
        if (absence == null) {
            absence = AbsenceValidee.builder().demandeId(demandeId).build();
        } else {
            // si les dates changent, on recalcule l'ancienne et la nouvelle période
            debut = debut.isBefore(absence.getDateDebut()) ? debut : absence.getDateDebut();
            fin = fin.isAfter(absence.getDateFin()) ? fin : absence.getDateFin();
        }
        absence.setEmployeId(dto.getEmployeId());
        absence.setDateDebut(dto.getDateDebut());
        absence.setDateFin(dto.getDateFin());
        absence.setType(dto.getType());
        absence.setValorisee(dto.getValorisee());
        absence.setAnnulee(false);
        absence.setDateMaj(LocalDateTime.now(clock));
        repository.save(absence);

        clotureService.recalculerPeriode(dto.getEmployeId(), debut, fin);
    }

    public void annuler(Long demandeId) {
        AbsenceValidee absence = repository.findById(demandeId).orElse(null);
        if (absence == null || absence.isAnnulee()) {
            return; // idempotent
        }
        absence.setAnnulee(true);
        absence.setDateMaj(LocalDateTime.now(clock));
        repository.save(absence);

        clotureService.recalculerPeriode(absence.getEmployeId(), absence.getDateDebut(), absence.getDateFin());
    }
}
