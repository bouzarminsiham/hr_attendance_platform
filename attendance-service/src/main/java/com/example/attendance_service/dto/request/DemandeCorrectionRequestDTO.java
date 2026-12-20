package com.example.attendance_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class DemandeCorrectionRequestDTO {

    @NotNull(message = "La date concernée est obligatoire")
    private LocalDate dateConcernee;

    private LocalTime heureArriveeProposee;
    private LocalTime heureDepartProposee;

    @NotBlank(message = "Le motif est obligatoire")
    private String motif;

    @NotNull(message = "Le créneau concerné est obligatoire")
    private Long creneauId;
}