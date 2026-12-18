package com.example.employes_service.repository;

import com.example.employes_service.entity.Poste;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PosteRepository extends JpaRepository<Poste, Long> {

    boolean existsByIntituleIgnoreCase(String intitule);

    boolean existsByIntituleIgnoreCaseAndIdPosteNot(String intitule, Long idPoste);
}
