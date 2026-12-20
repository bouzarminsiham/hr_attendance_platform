package com.example.attendance_service.repository;

import com.example.attendance_service.entity.DemandeCorrection;
import com.example.attendance_service.entity.StatutCorrection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DemandeCorrectionRepository extends JpaRepository<DemandeCorrection, Long> {

    List<DemandeCorrection> findByEmployeIdOrderByDateCreationDesc(Long employeId);

    List<DemandeCorrection> findByStatut(StatutCorrection statut);

    List<DemandeCorrection> findByStatutAndManagerId(StatutCorrection statut, Long managerId);

    /** Demandes restées en attente sur un mois désormais verrouillé. */
    List<DemandeCorrection> findByStatutAndDateConcerneeBefore(StatutCorrection statut, LocalDate date);
}
