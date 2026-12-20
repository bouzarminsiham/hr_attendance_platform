package com.example.attendance_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Duration;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CreneauInfo(Long idCreneau, LocalTime heureDebut, LocalTime heureFin) {

    public Duration duree() {
        return Duration.between(heureDebut, heureFin);
    }
}
