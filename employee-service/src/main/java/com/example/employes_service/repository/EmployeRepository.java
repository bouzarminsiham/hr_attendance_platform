package com.example.employes_service.repository;

import com.example.employes_service.entity.Employe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EmployeRepository extends JpaRepository<Employe, Long>, JpaSpecificationExecutor<Employe> {

    boolean existsByMatricule(String matricule);

    boolean existsByCin(String cin);

    boolean existsByCinAndIdEmployeNot(String cin, Long idEmploye);

    boolean existsByDepartement_IdDepartement(Long departementId);

    boolean existsByDepartement_IdDepartementAndActifTrue(Long departementId);

    boolean existsByPoste_IdPoste(Long posteId);

    boolean existsByProfil_IdProfil(Long profilId);

    boolean existsByManager_IdEmployeAndActifTrue(Long managerId);

    /** Ids des employés actifs (clôture nocturne du pointage). */
    @Query("select e.idEmploye from Employe e where e.actif = true order by e.idEmploye")
    List<Long> findIdsActifs();

    /** Pour chaque département : [idDepartement, nombre d'employés actifs]. */
    @Query("select e.departement.idDepartement, count(e) from Employe e " +
            "where e.actif = true and e.departement is not null group by e.departement.idDepartement")
    List<Object[]> compterActifsParDepartement();
}
