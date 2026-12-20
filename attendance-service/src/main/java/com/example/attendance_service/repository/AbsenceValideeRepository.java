package com.example.attendance_service.repository;

import com.example.attendance_service.entity.AbsenceValidee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceValideeRepository extends JpaRepository<AbsenceValidee, Long> {

    @Query("select a from AbsenceValidee a where a.employeId = :employeId and a.annulee = false "
            + "and :date between a.dateDebut and a.dateFin order by a.demandeId")
    List<AbsenceValidee> findActivesADate(@Param("employeId") Long employeId, @Param("date") LocalDate date);
}
