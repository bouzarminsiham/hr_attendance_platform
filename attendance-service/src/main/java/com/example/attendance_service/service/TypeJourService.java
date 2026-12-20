package com.example.attendance_service.service;

import com.example.attendance_service.client.ProfilInfo;
import com.example.attendance_service.entity.TypeJour;
import com.example.attendance_service.repository.JourFerieRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Nature d'un jour pour un employé : férié, repos (hors jours travaillés de son profil) ou travaillé. */
@Component
@RequiredArgsConstructor
public class TypeJourService {

    private final JourFerieRepository jourFerieRepository;

    public TypeJour categorie(ProfilInfo profil, LocalDate date) {
        if (jourFerieRepository.findByDate(date).isPresent()) {
            return TypeJour.FERIE;
        }
        if (!profil.travaille(date.getDayOfWeek())) {
            return TypeJour.REPOS;
        }
        return TypeJour.TRAVAILLE;
    }
}
