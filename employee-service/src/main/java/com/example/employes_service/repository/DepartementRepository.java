package com.example.employes_service.repository;

import com.example.employes_service.entity.Departement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartementRepository extends JpaRepository<Departement, Long> {

    boolean existsByDepartementNameIgnoreCase(String departementName);

    boolean existsByDepartementNameIgnoreCaseAndIdDepartementNot(String departementName, Long idDepartement);
}
