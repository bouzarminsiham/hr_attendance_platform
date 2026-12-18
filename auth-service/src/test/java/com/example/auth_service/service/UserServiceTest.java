package com.example.auth_service.service;

import com.example.auth_service.dto.CreateAdminRequest;
import com.example.auth_service.dto.CreateEmployeAccountRequest;
import com.example.auth_service.dto.UserResponse;
import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.exception.*;
import com.example.auth_service.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ApplicationEventPublisher events;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(email, null, "ROLE_ADMINISTRATEUR"));
    }

    private User compteEmploye() {
        return User.builder().idUser(2L).email("emp@test.com").roleUser(RoleUser.EMPLOYE)
                .employeId(42L).actif(true).build();
    }

    private User compteAdmin() {
        return User.builder().idUser(1L).email("admin@test.com").roleUser(RoleUser.ADMINISTRATEUR)
                .actif(true).build();
    }

    // ---------- création d'un administrateur ----------

    @Test
    void createAdministrateur_creeUnCompteAdministrateurSansEmploye() {
        when(passwordEncoder.encode("password123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse response = userService.createAdministrateur(new CreateAdminRequest("a@test.com", "password123"));

        assertThat(response.roleUser()).isEqualTo(RoleUser.ADMINISTRATEUR);
        assertThat(response.employeId()).isNull();
    }

    @Test
    void createAdministrateur_refuseUnEmailExistant() {
        when(userRepository.existsByEmail("a@test.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createAdministrateur(new CreateAdminRequest("a@test.com", "password123")))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    // ---------- création d'un compte employé (appel interne) ----------

    @Test
    void createCompteEmploye_genereUnMotDePasseEtPublieLEvenement() {
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse response = userService.createCompteEmploye(
                new CreateEmployeAccountRequest("emp@test.com", RoleUser.EMPLOYE, 42L));

        assertThat(response.employeId()).isEqualTo(42L);

        ArgumentCaptor<CompteCreeEvent> captor = ArgumentCaptor.forClass(CompteCreeEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().email()).isEqualTo("emp@test.com");
        assertThat(captor.getValue().motDePasseTemporaire()).hasSize(12);
    }

    @Test
    void createCompteEmploye_refuseLeRoleAdministrateur() {
        assertThatThrownBy(() -> userService.createCompteEmploye(
                new CreateEmployeAccountRequest("emp@test.com", RoleUser.ADMINISTRATEUR, 42L)))
                .isInstanceOf(InvalidRequestException.class);
        verifyNoInteractions(events);
    }

    @Test
    void createCompteEmploye_refuseUnEmailExistant() {
        when(userRepository.existsByEmail("emp@test.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createCompteEmploye(
                new CreateEmployeAccountRequest("emp@test.com", RoleUser.EMPLOYE, 42L)))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verifyNoInteractions(events);
    }

    @Test
    void createCompteEmploye_refuseUnEmployeDejaLie() {
        when(userRepository.findByEmployeId(42L)).thenReturn(Optional.of(compteEmploye()));

        assertThatThrownBy(() -> userService.createCompteEmploye(
                new CreateEmployeAccountRequest("autre@test.com", RoleUser.EMPLOYE, 42L)))
                .isInstanceOf(EmployeAlreadyLinkedException.class);
        verifyNoInteractions(events);
    }

    // ---------- statut ----------

    @Test
    void setActif_refuseUnCompteLieAUnEmploye() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(compteEmploye()));

        assertThatThrownBy(() -> userService.setActif(2L, false)).isInstanceOf(ConflictException.class);
    }

    @Test
    void setActif_refuseLAutoDesactivation() {
        loginAs("admin@test.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(compteAdmin()));

        assertThatThrownBy(() -> userService.setActif(1L, false)).isInstanceOf(ConflictException.class);
    }

    @Test
    void setActif_desactiveUnAutreAdministrateur() {
        loginAs("admin@test.com");
        User autre = User.builder().idUser(3L).email("autre-admin@test.com")
                .roleUser(RoleUser.ADMINISTRATEUR).actif(true).build();
        when(userRepository.findById(3L)).thenReturn(Optional.of(autre));

        userService.setActif(3L, false);

        assertThat(autre.isActif()).isFalse();
    }

    @Test
    void setActifByEmployeId_desactiveLeCompteLie() {
        User compte = compteEmploye();
        when(userRepository.findByEmployeId(42L)).thenReturn(Optional.of(compte));

        userService.setActifByEmployeId(42L, false);

        assertThat(compte.isActif()).isFalse();
    }

    @Test
    void setActifByEmployeId_sansCompte_leveUneErreur() {
        when(userRepository.findByEmployeId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.setActifByEmployeId(99L, false))
                .isInstanceOf(UserNotFoundException.class);
    }

    // ---------- rôle ----------

    @Test
    void updateRole_promeutUnEmployeEnManager() {
        User compte = compteEmploye();
        when(userRepository.findById(2L)).thenReturn(Optional.of(compte));

        UserResponse response = userService.updateRole(2L, RoleUser.MANAGER);

        assertThat(response.roleUser()).isEqualTo(RoleUser.MANAGER);
    }

    @Test
    void updateRole_refuseDeFaireUnEmployeAdministrateur() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(compteEmploye()));

        assertThatThrownBy(() -> userService.updateRole(2L, RoleUser.ADMINISTRATEUR))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void updateRole_refuseLeChangementDUnCompteAdministrateurSansEmploye() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(compteAdmin()));

        assertThatThrownBy(() -> userService.updateRole(1L, RoleUser.RH)).isInstanceOf(ConflictException.class);
    }
}
