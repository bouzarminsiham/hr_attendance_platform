package com.example.attendance_service.service;

import com.example.attendance_service.dto.response.JourPresenceResponseDTO;
import com.example.attendance_service.entity.JourCloture;
import com.example.attendance_service.entity.StatutJour;
import com.example.attendance_service.exception.BadRequestException;
import com.example.attendance_service.repository.JourClotureRepository;
import com.example.attendance_service.repository.JourClotureSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Vue RH des journées clôturées (retards, anomalies, absences...). Seules les journées déjà clôturées existent. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PresenceService {

    private static final int TAILLE_MAX = 200;

    private final JourClotureRepository jourClotureRepository;
    private final Clock clock;

    @PreAuthorize("hasAnyRole('RH','ADMINISTRATEUR')")
    public Page<JourPresenceResponseDTO> rechercher(LocalDate du, LocalDate au, List<StatutJour> statuts,
                                                    Long employeId, Pageable pageable) {
        LocalDate fin = au != null ? au : LocalDate.now(clock).minusDays(1);
        LocalDate debut = du != null ? du : fin.withDayOfMonth(1);
        if (debut.isAfter(fin)) {
            throw new BadRequestException("La date de début doit être antérieure ou égale à la date de fin");
        }
        // tri imposé (le plus récent d'abord) avec un critère unique pour une pagination stable
        Pageable page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), TAILLE_MAX),
                Sort.by(Sort.Order.desc("dateJour"), Sort.Order.asc("employeId"), Sort.Order.asc("idJourCloture")));
        return jourClotureRepository.findAll(JourClotureSpecifications.filtre(debut, fin, statuts, employeId), page)
                .map(this::versDto);
    }

    private JourPresenceResponseDTO versDto(JourCloture j) {
        JourPresenceResponseDTO dto = new JourPresenceResponseDTO();
        dto.setIdJourCloture(j.getIdJourCloture());
        dto.setEmployeId(j.getEmployeId());
        dto.setDateJour(j.getDateJour());
        dto.setStatut(j.getStatut());
        dto.setMotifAnomalie(j.getMotifAnomalie());
        dto.setDureeTravaillee(j.getDureeTravaillee());
        dto.setDureeManquante(j.getDureeManquante());
        dto.setDureeHeuresSup(j.getDureeHeuresSup());
        dto.setDureeHeuresSupEnAttente(j.getDureeHeuresSupEnAttente());
        return dto;
    }
}
