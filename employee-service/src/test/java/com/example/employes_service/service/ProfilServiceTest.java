package com.example.employes_service.service;

import com.example.employes_service.dto.request.ProfilRequestDTO;
import com.example.employes_service.entity.Creneau;
import com.example.employes_service.exception.BadRequestException;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.CreneauRepository;
import com.example.employes_service.repository.EmployeRepository;
import com.example.employes_service.repository.ProfilRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfilServiceTest {

    @Mock private ProfilRepository profilRepository;
    @Mock private CreneauRepository creneauRepository;
    @Mock private EmployeRepository employeRepository;
    @Spy private ReferenceMapper mapper = new ReferenceMapper();

    @InjectMocks
    private ProfilService profilService;


    private Creneau creneau(Long id, String debut, String fin) {
        return Creneau.builder().idCreneau(id)
                .heureDebut(LocalTime.parse(debut)).heureFin(LocalTime.parse(fin)).build();
    }

    private ProfilRequestDTO requete(Set<Long> ids) {
        ProfilRequestDTO dto = new ProfilRequestDTO();
        dto.setNom("Administratif");
        dto.setJoursTravailles(Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY));
        dto.setCreneauIds(ids);
        return dto;
    }

    @Test
    void create_refuseDesCreneauxQuiSeChevauchent() {
        Set<Long> ids = Set.of(1L, 2L);
        when(creneauRepository.findAllById(ids))
                .thenReturn(List.of(creneau(1L, "08:00", "12:00"), creneau(2L, "11:00", "15:00")));

        assertThatThrownBy(() -> profilService.create(requete(ids))).isInstanceOf(BadRequestException.class);
        verify(profilRepository, never()).save(any());
    }

    @Test
    void create_accepteDeuxCreneauxAvecPause() {
        Set<Long> ids = Set.of(1L, 2L);
        when(creneauRepository.findAllById(ids))
                .thenReturn(List.of(creneau(1L, "08:00", "12:00"), creneau(2L, "14:00", "18:00")));
        when(profilRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = profilService.create(requete(ids));

        assertThat(result.getCreneaux()).hasSize(2);
        assertThat(result.getCreneaux().get(0).getHeureDebut()).isEqualTo(LocalTime.of(8, 0));
    }

    @Test
    void delete_refuseSiUnEmployeUtiliseLeProfil() {
        when(profilRepository.findById(1L)).thenReturn(Optional.of(
                com.example.employes_service.entity.Profil.builder().idProfil(1L).nom("X").build()));
        when(employeRepository.existsByProfil_IdProfil(1L)).thenReturn(true);

        assertThatThrownBy(() -> profilService.delete(1L)).isInstanceOf(ConflictException.class);
    }
}
