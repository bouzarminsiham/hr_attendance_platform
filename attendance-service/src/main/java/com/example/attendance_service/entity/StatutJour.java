package com.example.attendance_service.entity;

public enum StatutJour {
    PRESENT,
    RETARD,
    IRREGULIER,              // pointage incomplet (pas de départ enregistré)
    ABSENCE_VALORISEE,       // absence validée, comptée comme travaillé
    ABSENCE_NON_VALORISEE,   // absence validée, jour neutre
    ANOMALIE,                // jour travaillé sans pointage ni absence validée
    REPOS,                   // jour hors des jours travaillés du profil, sans pointage
    FERIE                    // jour férié, sans pointage
}
