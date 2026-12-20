package com.example.attendance_service.repository;

import com.example.attendance_service.entity.Pointage;
import com.example.attendance_service.entity.StatusPointage;
import com.example.attendance_service.entity.StatutValidationHeuresSup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PointageRepository extends JpaRepository<Pointage, Long> {

    List<Pointage> findByEmployeIdAndDatePointage(Long employeId, LocalDate date);

    /** Arrivée enregistrée sans départ : le prochain scan sera un départ. */
    Optional<Pointage> findFirstByEmployeIdAndDatePointageAndHeureDepartIsNullOrderByHeureArriveeAsc(Long employeId, LocalDate date);

    Optional<Pointage> findByEmployeIdAndDatePointageAndCreneauId(Long employeId, LocalDate date, Long creneauId);

    List<Pointage> findByEmployeIdOrderByDatePointageDescHeureArriveeDesc(Long employeId);

    List<Pointage> findByStatus(StatusPointage status);

    List<Pointage> findByStatutHeuresSup(StatutValidationHeuresSup statut);

    List<Pointage> findByStatutHeuresSupAndManagerId(StatutValidationHeuresSup statut, Long managerId);
}
