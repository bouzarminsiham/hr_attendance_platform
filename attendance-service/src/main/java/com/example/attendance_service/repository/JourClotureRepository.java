package com.example.attendance_service.repository;

import com.example.attendance_service.entity.JourCloture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JourClotureRepository extends JpaRepository<JourCloture, Long>, JpaSpecificationExecutor<JourCloture> {

    Optional<JourCloture> findByEmployeIdAndDateJour(Long employeId, LocalDate dateJour);

    List<JourCloture> findByEmployeIdAndDateJourBetween(Long employeId, LocalDate debut, LocalDate fin);
}
