package com.example.employes_service.service;

import com.example.employes_service.dto.request.CreneauRequestDTO;
import com.example.employes_service.entity.Creneau;
import com.example.employes_service.exception.BadRequestException;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.CreneauRepository;
import com.example.employes_service.repository.ProfilRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreneauServiceTest {

    @Mock private CreneauRepository creneauRepository;
    @Mock private ProfilRepository profilRepository;
    @Spy private ReferenceMapper mapper = new ReferenceMapper();

    @InjectMocks
    private CreneauService creneauService;

    private CreneauRequestDTO requete(String debut, String fin) {
        CreneauRequestDTO dto = new CreneauRequestDTO();
        dto.setHeureDebut(LocalTime.parse(debut));
        dto.setHeureFin(LocalTime.parse(fin));
        return dto;
    }

    @Test
    void create_refuseUneFinAvantLeDebut() {
        assertThatThrownBy(() -> creneauService.create(requete("12:00", "08:00")))
                .isInstanceOf(BadRequestException.class);
        verify(creneauRepository, never()).save(any());
    }

    @Test
    void create_refuseUnCreneauExistant() {
        when(creneauRepository.existsByHeureDebutAndHeureFin(LocalTime.of(8, 0), LocalTime.of(12, 0)))
                .thenReturn(true);

        assertThatThrownBy(() -> creneauService.create(requete("08:00", "12:00")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void delete_refuseSiUnProfilUtiliseLeCreneau() {
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(Creneau.builder().idCreneau(1L).build()));
        when(profilRepository.utiliseCreneau(1L)).thenReturn(true);

        assertThatThrownBy(() -> creneauService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(creneauRepository, never()).delete(any());
    }
}
