package com.example.employes_service.repository;

import com.example.employes_service.entity.Profil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfilRepository extends JpaRepository<Profil, Long> {

    boolean existsByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCaseAndIdProfilNot(String nom, Long idProfil);

    @Query("select count(p) > 0 from Profil p join p.creneaux c where c.idCreneau = :creneauId")
    boolean utiliseCreneau(@Param("creneauId") Long creneauId);
}
