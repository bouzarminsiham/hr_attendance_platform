package com.example.attendance_service.entity;

/** Cause d'un jour clôturé en ANOMALIE ou IRREGULIER. */
public enum MotifAnomalie {
    AUCUN_POINTAGE,     // jour travaillé sans pointage ni absence validée
    SORTIE_MANQUANTE,   // arrivée enregistrée sans départ
    RETARD_EXCESSIF,    // arrivée au-delà de la tolérance de retard
    DEPART_ANTICIPE     // départ avant la fin du créneau
}
