package com.example.leave_service.repository;

import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class DemandeSpecifications {

    private DemandeSpecifications() {
    }

    /** Filtres optionnels ; un filtre null est ignoré. */
    public static Specification<DemandeAbsence> filtre(StatutDemande statut, Long employeId) {
        return (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (statut != null) {
                predicats.add(cb.equal(root.get("statut"), statut));
            }
            if (employeId != null) {
                predicats.add(cb.equal(root.get("employeId"), employeId));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
    }
}
