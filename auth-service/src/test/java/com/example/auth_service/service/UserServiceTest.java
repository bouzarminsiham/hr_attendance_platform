package com.example.auth_service.service;

import com.example.auth_service.dto.CreateUserRequest;
import com.example.auth_service.dto.UserResponse;
import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("someone@test.com", null, "ROLE_" + role));
    }

    @Test
    void rh_cannotCreateAdministrateur() {
        loginAs("RH");
        CreateUserRequest request = new CreateUserRequest("a@test.com", "password123", RoleUser.ADMINISTRATEUR, null);

        assertThatThrownBy(() -> userService.createUser(request)).isInstanceOf(AccessDeniedException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void rh_canCreateEmploye_andGetTemporaryPassword() {
        loginAs("RH");
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse response = userService.createUser(new CreateUserRequest("e@test.com", null, RoleUser.EMPLOYE, 5L));

        assertThat(response.motDePasseTemporaire()).hasSize(12);
        assertThat(response.employeId()).isEqualTo(5L);
    }

    @Test
    void administrateur_canCreateAdministrateur() {
        loginAs("ADMINISTRATEUR");
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse response = userService.createUser(
                new CreateUserRequest("admin2@test.com", "password123", RoleUser.ADMINISTRATEUR, null));

        assertThat(response.roleUser()).isEqualTo(RoleUser.ADMINISTRATEUR);
        assertThat(response.motDePasseTemporaire()).isNull();
    }

    @Test
    void rh_cannotDeactivateAdministrateur() {
        loginAs("RH");
        User admin = User.builder().idUser(1L).email("admin@test.com").roleUser(RoleUser.ADMINISTRATEUR).actif(true).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.setActif(1L, false)).isInstanceOf(AccessDeniedException.class);
        assertThat(admin.isActif()).isTrue();
    }

    @Test
    void rh_canDeactivateEmploye() {
        loginAs("RH");
        User employe = User.builder().idUser(2L).email("e@test.com").roleUser(RoleUser.EMPLOYE).actif(true).build();
        when(userRepository.findByEmployeId(9L)).thenReturn(Optional.of(employe));

        userService.setActifByEmployeId(9L, false);

        assertThat(employe.isActif()).isFalse();
    }
}
