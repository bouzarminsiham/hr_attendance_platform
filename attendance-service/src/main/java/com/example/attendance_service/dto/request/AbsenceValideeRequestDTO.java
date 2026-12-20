package com.example.attendance_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Corps de PUT /internal/absences/{demandeId}, envoyé par leave-service. */
@Getter
@Setter
public class AbsenceValideeRequestDTO {

    @NotNull
    private Long employeId;

    @NotNull
    private LocalDate dateDebut;

    @NotNull
    private LocalDate dateFin;

    @NotBlank
    private String type;

    @NotNull
    private Boolean valorisee;
}
