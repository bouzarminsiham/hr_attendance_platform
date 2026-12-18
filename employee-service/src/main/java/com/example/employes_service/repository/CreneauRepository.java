package com.example.employes_service.repository;

import com.example.employes_service.entity.Creneau;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalTime;
import java.util.List;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {

    boolean existsByHeureDebutAndHeureFin(LocalTime heureDebut, LocalTime heureFin);

    List<Creneau> findAllByOrderByHeureDebutAsc();
}
