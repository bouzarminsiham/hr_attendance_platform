package com.example.attendance_service.repository;

import com.example.attendance_service.entity.JourCloture;
import com.example.attendance_service.entity.StatutJour;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class JourClotureSpecifications {

    private JourClotureSpecifications() {
    }

    /** Journées clôturées entre du et au (inclus), filtrables par statut et par employé. */
    public static Specification<JourCloture> filtre(LocalDate du, LocalDate au, Collection<StatutJour> statuts, Long employeId) {
        return (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            predicats.add(cb.between(root.get("dateJour"), du, au));
            if (statuts != null && !statuts.isEmpty()) {
                predicats.add(root.get("statut").in(statuts));
            }
            if (employeId != null) {
                predicats.add(cb.equal(root.get("employeId"), employeId));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
    }
}
