package com.example.employes_service.repository;

import com.example.employes_service.entity.Employe;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class EmployeSpecifications {

    private EmployeSpecifications() {
    }

    /** Filtres optionnels ; un filtre null est ignoré. q cherche dans nom, prénom et matricule. */
    public static Specification<Employe> filtre(Long departementId, Long posteId, Long managerId,
                                                Boolean actif, String q) {
        return (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (departementId != null) {
                predicats.add(cb.equal(root.get("departement").get("idDepartement"), departementId));
            }
            if (posteId != null) {
                predicats.add(cb.equal(root.get("poste").get("idPoste"), posteId));
            }
            if (managerId != null) {
                predicats.add(cb.equal(root.get("manager").get("idEmploye"), managerId));
            }
            if (actif != null) {
                predicats.add(cb.equal(root.get("actif"), actif));
            }
            if (q != null && !q.isBlank()) {
                String motif = "%" + q.trim().toLowerCase() + "%";
                predicats.add(cb.or(
                        cb.like(cb.lower(root.get("lastName")), motif),
                        cb.like(cb.lower(root.get("firstName")), motif),
                        cb.like(cb.lower(root.get("matricule")), motif)));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
    }
}
