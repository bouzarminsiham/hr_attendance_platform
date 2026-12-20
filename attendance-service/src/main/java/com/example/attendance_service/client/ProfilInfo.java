package com.example.attendance_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Profil horaire d'un employé, tel que fourni par employee-service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProfilInfo(Long idProfil, String nom, Set<DayOfWeek> joursTravailles, List<CreneauInfo> creneaux) {

    public List<CreneauInfo> creneauxTries() {
        return creneaux == null ? List.of()
                : creneaux.stream().sorted(Comparator.comparing(CreneauInfo::heureDebut)).toList();
    }

    public Duration dureeAttendue() {
        return creneauxTries().stream().map(CreneauInfo::duree).reduce(Duration.ZERO, Duration::plus);
    }

    public boolean travaille(DayOfWeek jour) {
        return joursTravailles != null && joursTravailles.contains(jour);
    }
}
