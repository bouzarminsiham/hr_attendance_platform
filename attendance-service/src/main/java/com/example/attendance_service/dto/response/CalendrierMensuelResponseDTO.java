package com.example.attendance_service.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.YearMonth;
import java.util.List;

@Getter
@Setter
public class CalendrierMensuelResponseDTO {
    private Long employeId;
    private YearMonth mois;
    private List<JourCalendrierDTO> jours;
}