package com.example.employes_service.service;

import com.example.employes_service.dto.request.DepartementRequestDTO;
import com.example.employes_service.entity.Departement;
import com.example.employes_service.exception.ConflictException;
import com.example.employes_service.exception.NotFoundException;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.DepartementRepository;
import com.example.employes_service.repository.EmployeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartementServiceTest {

    @Mock private DepartementRepository departementRepository;
    @Mock private EmployeRepository employeRepository;
    @Spy private ReferenceMapper mapper = new ReferenceMapper();

    @InjectMocks
    private DepartementService departementService;

    private Departement departement() {
        return Departement.builder().idDepartement(1L).departementName("IT").actif(true).build();
    }

    @Test
    void create_refuseUnNomExistantSansDistinctionDeCasse() {
        DepartementRequestDTO dto = new DepartementRequestDTO();
        dto.setDepartementName("it");
        when(departementRepository.existsByDepartementNameIgnoreCase("it")).thenReturn(true);

        assertThatThrownBy(() -> departementService.create(dto)).isInstanceOf(ConflictException.class);
        verify(departementRepository, never()).save(any());
    }

    @Test
    void delete_refuseSiDesEmployesLUtilisent() {
        when(departementRepository.findById(1L)).thenReturn(Optional.of(departement()));
        when(employeRepository.existsByDepartement_IdDepartement(1L)).thenReturn(true);

        assertThatThrownBy(() -> departementService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(departementRepository, never()).delete(any());
    }

    @Test
    void delete_reussitSiAucunEmploye() {
        Departement d = departement();
        when(departementRepository.findById(1L)).thenReturn(Optional.of(d));

        departementService.delete(1L);

        verify(departementRepository).delete(d);
    }

    @Test
    void delete_departementInconnu() {
        when(departementRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departementService.delete(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void changerStatut_refuseLaDesactivationSiEmployesActifs() {
        when(departementRepository.findById(1L)).thenReturn(Optional.of(departement()));
        when(employeRepository.existsByDepartement_IdDepartementAndActifTrue(1L)).thenReturn(true);

        assertThatThrownBy(() -> departementService.changerStatut(1L, false)).isInstanceOf(ConflictException.class);
    }

    @Test
    void changerStatut_desactiveUnDepartementVide() {
        Departement d = departement();
        when(departementRepository.findById(1L)).thenReturn(Optional.of(d));

        var result = departementService.changerStatut(1L, false);

        assertThat(result.isActif()).isFalse();
    }
}
