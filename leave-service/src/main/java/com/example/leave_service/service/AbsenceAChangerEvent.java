package com.example.leave_service.service;

/** Publié après une validation ou une annulation (d'une demande validée) à transmettre au pointage. */
public record AbsenceAChangerEvent(Long idDemande) {
}
