package com.example.employes_service.service;

import com.example.employes_service.client.AuthServiceClient;
import com.example.employes_service.dto.RoleUtilisateur;
import com.example.employes_service.dto.request.AffectationRequestDTO;
import com.example.employes_service.dto.request.CreateEmployeRequestDTO;
import com.example.employes_service.dto.response.EmployeResponseDTO;
import com.example.employes_service.entity.Departement;
import com.example.employes_service.entity.Employe;
import com.example.employes_service.entity.Poste;
import com.example.employes_service.entity.Profil;
import com.example.employes_service.exception.*;
import com.example.employes_service.mapper.EmployeMapper;
import com.example.employes_service.mapper.ReferenceMapper;
import com.example.employes_service.repository.*;
import com.example.employes_service.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeServiceTest {

    @Mock private EmployeRepository employeRepository;
    @Mock private DepartementRepository departementRepository;
    @Mock private PosteRepository posteRepository;
    @Mock private ProfilRepository profilRepository;
    @Mock private AuthServiceClient authServiceClient;
    @Mock private CurrentUser currentUser;
    @Spy private EmployeMapper employeMapper = new EmployeMapper();
    @Spy private ReferenceMapper referenceMapper = new ReferenceMapper();

    @InjectMocks
    private EmployeService employeService;

    private CreateEmployeRequestDTO dto;
    private Departement departement;
    private Poste poste;
    private Profil profil;

    @BeforeEach
    void setUp() {
        dto = new CreateEmployeRequestDTO();
        dto.setMatricule("EMP001");
        dto.setLastName("Ben Ali");
        dto.setFirstName("Sami");
        dto.setCin("AB123456");
        dto.setDepartementId(1L);
        dto.setPosteId(1L);
        dto.setProfilId(1L);
        dto.setEmail("sami@test.com");
        dto.setRole(RoleUtilisateur.EMPLOYE);

        departement = Departement.builder().idDepartement(1L).departementName("IT").actif(true).build();
        poste = Poste.builder().idPoste(1L).intitule("Dev").build();
        profil = Profil.builder().idProfil(1L).nom("Administratif").build();
    }

    private void stubReferences() {
        when(departementRepository.findById(1L)).thenReturn(Optional.of(departement));
        when(posteRepository.findById(1L)).thenReturn(Optional.of(poste));
        when(profilRepository.findById(1L)).thenReturn(Optional.of(profil));
    }

    private Employe employe(Long id) {
        return Employe.builder().idEmploye(id).matricule("M" + id).actif(true).build();
    }

    // ---------- création ----------

    @Test
    void create_reussit_etCreeLeCompte() {
        stubReferences();
        when(employeRepository.save(any(Employe.class))).thenAnswer(i -> {
            Employe e = i.getArgument(0);
            e.setIdEmploye(10L);
            return e;
        });

        EmployeResponseDTO result = employeService.create(dto);

        assertThat(result.getIdEmploye()).isEqualTo(10L);
        assertThat(result.getProfilNom()).isEqualTo("Administratif");
        verify(authServiceClient).creerCompte("sami@test.com", "EMPLOYE", 10L);
    }

    @Test
    void create_refuseLeRoleAdministrateur() {
        dto.setRole(RoleUtilisateur.ADMINISTRATEUR);

        assertThatThrownBy(() -> employeService.create(dto)).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(authServiceClient);
        verify(employeRepository, never()).save(any());
    }

    @Test
    void create_refuseUnMatriculeExistant() {
        when(employeRepository.existsByMatricule("EMP001")).thenReturn(true);

        assertThatThrownBy(() -> employeService.create(dto)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(authServiceClient);
    }

    @Test
    void create_refuseUnDepartementDesactive() {
        departement.setActif(false);
        when(departementRepository.findById(1L)).thenReturn(Optional.of(departement));

        assertThatThrownBy(() -> employeService.create(dto)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(authServiceClient);
    }

    @Test
    void create_propageLEchecDuCompte() {
        stubReferences();
        when(employeRepository.save(any(Employe.class))).thenAnswer(i -> {
            Employe e = i.getArgument(0);
            e.setIdEmploye(10L);
            return e;
        });
        doThrow(new CompteUtilisateurException("conflit", 409))
                .when(authServiceClient).creerCompte("sami@test.com", "EMPLOYE", 10L);

        // l'exception remonte : la transaction annule l'enregistrement de l'employé
        assertThatThrownBy(() -> employeService.create(dto)).isInstanceOf(CompteUtilisateurException.class);
    }

    // ---------- périmètre de lecture ----------

    @Test
    void rechercher_managerSansFicheEmploye_estRefuse() {
        when(currentUser.hasAnyRole("ADMINISTRATEUR", "RH")).thenReturn(false);
        when(currentUser.employeId()).thenReturn(null);

        assertThatThrownBy(() -> employeService.rechercher(null, null, null, null, null, PageRequest.of(0, 10)))
                .isInstanceOf(AucuneFicheEmployeException.class);
    }

    @Test
    void getById_managerHorsDeSonEquipe_estRefuse() {
        Employe cible = employe(2L);
        when(employeRepository.findById(2L)).thenReturn(Optional.of(cible));
        when(currentUser.hasAnyRole("ADMINISTRATEUR", "RH")).thenReturn(false);
        when(currentUser.employeId()).thenReturn(5L);
        when(currentUser.hasAnyRole("MANAGER")).thenReturn(true);

        assertThatThrownBy(() -> employeService.getById(2L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getById_managerVoitSonSubordonneSansCinNiNaissance() {
        Employe manager = employe(5L);
        Employe cible = employe(2L);
        cible.setCin("AB123456");
        cible.setManager(manager);
        when(employeRepository.findById(2L)).thenReturn(Optional.of(cible));
        when(currentUser.hasAnyRole("ADMINISTRATEUR", "RH")).thenReturn(false);
        when(currentUser.employeId()).thenReturn(5L);
        when(currentUser.hasAnyRole("MANAGER")).thenReturn(true);

        EmployeResponseDTO result = employeService.getById(2L);

        assertThat(result.getCin()).isNull();
        assertThat(result.getBirthDate()).isNull();
        assertThat(result.getManagerId()).isEqualTo(5L);
    }

    @Test
    void getById_employeNeVoitPasLaFicheDUnAutre() {
        when(employeRepository.findById(2L)).thenReturn(Optional.of(employe(2L)));
        when(currentUser.hasAnyRole("ADMINISTRATEUR", "RH")).thenReturn(false);
        when(currentUser.employeId()).thenReturn(7L);
        when(currentUser.hasAnyRole("MANAGER")).thenReturn(false);

        assertThatThrownBy(() -> employeService.getById(2L)).isInstanceOf(ForbiddenException.class);
    }

    // ---------- désactivation ----------

    @Test
    void changerStatut_refuseLAutoDesactivation() {
        when(employeRepository.findById(1L)).thenReturn(Optional.of(employe(1L)));
        when(currentUser.employeId()).thenReturn(1L);

        assertThatThrownBy(() -> employeService.changerStatut(1L, false)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(authServiceClient);
    }

    @Test
    void changerStatut_refuseSiLEmployeEstManagerDActifs() {
        when(employeRepository.findById(2L)).thenReturn(Optional.of(employe(2L)));
        when(currentUser.employeId()).thenReturn(99L);
        when(employeRepository.existsByManager_IdEmployeAndActifTrue(2L)).thenReturn(true);

        assertThatThrownBy(() -> employeService.changerStatut(2L, false)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(authServiceClient);
    }

    @Test
    void changerStatut_desactiveLaFicheEtLeCompte() {
        Employe e = employe(2L);
        when(employeRepository.findById(2L)).thenReturn(Optional.of(e));
        when(currentUser.employeId()).thenReturn(99L);

        EmployeResponseDTO result = employeService.changerStatut(2L, false);

        assertThat(result.isActif()).isFalse();
        verify(authServiceClient).changerStatut(2L, false);
    }

    // ---------- hiérarchie ----------

    @Test
    void affecter_refuseUnCycleDeManagers() {
        Employe e1 = employe(1L);
        Employe e2 = employe(2L);
        e2.setManager(e1); // e2 a pour manager e1 : désigner e2 comme manager de e1 crée un cycle
        when(employeRepository.findById(1L)).thenReturn(Optional.of(e1));
        when(employeRepository.findById(2L)).thenReturn(Optional.of(e2));

        AffectationRequestDTO req = new AffectationRequestDTO();
        req.setManagerId(2L);

        assertThatThrownBy(() -> employeService.affecter(1L, req)).isInstanceOf(ConflictException.class);
    }

    @Test
    void affecter_refuseQuUnEmployeSoitSonPropreManager() {
        when(employeRepository.findById(1L)).thenReturn(Optional.of(employe(1L)));
        AffectationRequestDTO req = new AffectationRequestDTO();
        req.setManagerId(1L);

        assertThatThrownBy(() -> employeService.affecter(1L, req)).isInstanceOf(BadRequestException.class);
    }
}
