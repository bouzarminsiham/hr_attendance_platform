package com.example.document_service.dto;

import java.time.LocalDate;

public record CinDTO(String nom, String prenom, String numero, LocalDate dateNaissance) {
}