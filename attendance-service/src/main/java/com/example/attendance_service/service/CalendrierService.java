package com.example.attendance_service.service;

import com.example.attendance_service.dto.response.CalendrierMensuelResponseDTO;
import com.example.attendance_service.dto.response.JourCalendrierDTO;
import com.example.attendance_service.entity.JourCloture;
import com.example.attendance_service.entity.JourFerie;
import com.example.attendance_service.repository.JourClotureRepository;
import com.example.attendance_service.repository.JourFerieRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendrierService {

    private final JourClotureRepository jourClotureRepository;
    private final JourFerieRepository jourFerieRepository;

    public CalendrierMensuelResponseDTO getCalendrier(Long employeId, YearMonth mois) {
        LocalDate premier = mois.atDay(1);
        LocalDate dernier = mois.atEndOfMonth();

        Map<LocalDate, JourCloture> clotures = jourClotureRepository
                .findByEmployeIdAndDateJourBetween(employeId, premier, dernier).stream()
                .collect(Collectors.toMap(JourCloture::getDateJour, Function.identity()));
        Map<LocalDate, JourFerie> feries = jourFerieRepository.findByDateBetween(premier, dernier).stream()
                .collect(Collectors.toMap(JourFerie::getDate, Function.identity()));

        List<JourCalendrierDTO> jours = new ArrayList<>();
        for (LocalDate d = premier; !d.isAfter(dernier); d = d.plusDays(1)) {
            JourCalendrierDTO dto = new JourCalendrierDTO();
            dto.setDate(d);
            dto.setWeekend(d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY);
            JourFerie ferie = feries.get(d);
            if (ferie != null) {
                dto.setFerie(true);
                dto.setLibelleFerie(ferie.getLibelle());
            }
            JourCloture cloture = clotures.get(d);
            if (cloture != null) {
                dto.setStatut(cloture.getStatut());
                dto.setDureeTravaillee(cloture.getDureeTravaillee());
                dto.setDureeHeuresSup(cloture.getDureeHeuresSup());
                dto.setMotifAnomalie(cloture.getMotifAnomalie());
            }
            jours.add(dto);
        }
        CalendrierMensuelResponseDTO response = new CalendrierMensuelResponseDTO();
        response.setEmployeId(employeId);
        response.setMois(mois);
        response.setJours(jours);
        return response;
    }
}
