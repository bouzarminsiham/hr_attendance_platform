package com.example.leave_service.repository;

import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface DemandeAbsenceRepository
        extends JpaRepository<DemandeAbsence, Long>, JpaSpecificationExecutor<DemandeAbsence> {

    List<DemandeAbsence> findByEmployeIdOrderByDateCreationDesc(Long employeId);

    List<DemandeAbsence> findByStatutOrderByDateCreationAsc(StatutDemande statut);

    List<DemandeAbsence> findByManagerIdAndStatutOrderByDateCreationAsc(Long managerId, StatutDemande statut);

    /** Une période déjà couverte par une demande en cours ou validée ne peut pas être redemandée. */
    @Query("select count(d) > 0 from DemandeAbsence d where d.employeId = :employeId and d.statut in (:statuts) "
            + "and d.dateDebut <= :fin and d.dateFin >= :debut")
    boolean existeChevauchement(@Param("employeId") Long employeId,
                                @Param("statuts") Collection<StatutDemande> statuts,
                                @Param("debut") LocalDate debut,
                                @Param("fin") LocalDate fin);

    /** Demandes dont la validation ou l'annulation n'a pas encore été transmise au pointage. */
    @Query("select d.idDemande from DemandeAbsence d where d.pointageAJour = false and d.tentativesSync < :max "
            + "order by d.idDemande")
    List<Long> findIdsASynchroniser(@Param("max") int max);
}
