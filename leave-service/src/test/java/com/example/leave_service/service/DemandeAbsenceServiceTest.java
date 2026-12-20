package com.example.leave_service.service;

import com.example.leave_service.client.EmployeInfo;
import com.example.leave_service.client.EmployeServiceClient;
import com.example.leave_service.dto.DemandeRequestDTO;
import com.example.leave_service.dto.DemandeResponseDTO;
import com.example.leave_service.entity.DemandeAbsence;
import com.example.leave_service.entity.StatutDemande;
import com.example.leave_service.entity.TypeAbsence;
import com.example.leave_service.exception.*;
import com.example.leave_service.mapper.DemandeMapper;
import com.example.leave_service.repository.DemandeAbsenceRepository;
import com.example.leave_service.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemandeAbsenceServiceTest {

    @Mock private DemandeAbsenceRepository repository;
    @Mock private EmployeServiceClient employeClient;
    @Mock private ApplicationEventPublisher events;
    @Spy private DemandeMapper mapper = new DemandeMapper();
    @Spy private CurrentUser currentUser = new CurrentUser();

    @InjectMocks
    private DemandeAbsenceService service;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String role, Long employeId, Long userId) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "HS256").subject("u@test.com")
                .claim("role", role).claim("userId", userId);
        if (employeId != null) {
            b.claim("employeId", employeId);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(b.build(), List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    // demande de l'employé 7, dont le manager direct est l'employé 3
    private DemandeAbsence demande(StatutDemande statut) {
        return DemandeAbsence.builder().idDemande(1L).employeId(7L).managerId(3L).type(TypeAbsence.CONGE)
                .dateDebut(LocalDate.of(2026, 12, 21)).dateFin(LocalDate.of(2026, 12, 23))
                .motif("Congé annuel").statut(statut).build();
    }

    private DemandeRequestDTO requete(LocalDate debut, LocalDate fin) {
        DemandeRequestDTO dto = new DemandeRequestDTO();
        dto.setType(TypeAbsence.CONGE);
        dto.setDateDebut(debut);
        dto.setDateFin(fin);
        dto.setMotif("Congé annuel");
        return dto;
    }

    // ---------- création ----------

    @Test
    void creer_sansFicheEmploye_estRefuse() {
        loginAs("ADMINISTRATEUR", null, 1L);

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))))
                .isInstanceOf(AucuneFicheEmployeException.class);
    }

    @Test
    void creer_refuseUneFinAvantLeDebut() {
        loginAs("EMPLOYE", 7L, 70L);

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 21))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void creer_refuseUneMemePeriodeDejaDemandee() {
        loginAs("EMPLOYE", 7L, 70L);
        when(repository.existeChevauchement(eq(7L), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void creer_refuseUnEmployeDesactive() {
        loginAs("EMPLOYE", 7L, 70L);
        when(employeClient.getEmploye(7L)).thenReturn(new EmployeInfo(7L, false, 3L));

        assertThatThrownBy(() -> service.creer(requete(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void creer_avecManager_vaAuManagerEnPremier() {
        loginAs("EMPLOYE", 7L, 70L);
        when(employeClient.getEmploye(7L)).thenReturn(new EmployeInfo(7L, true, 3L));
        when(repository.save(any(DemandeAbsence.class))).thenAnswer(i -> i.getArgument(0));

        DemandeResponseDTO result = service.creer(requete(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22)));

        assertThat(result.getStatut()).isEqualTo(StatutDemande.EN_ATTENTE_MANAGER);
        assertThat(result.getManagerId()).isEqualTo(3L);
        assertThat(result.getEmployeId()).isEqualTo(7L);
    }

    @Test
    void creer_sansManager_vaDirectementAuRh() {
        loginAs("EMPLOYE", 7L, 70L);
        when(employeClient.getEmploye(7L)).thenReturn(new EmployeInfo(7L, true, null));
        when(repository.save(any(DemandeAbsence.class))).thenAnswer(i -> i.getArgument(0));

        DemandeResponseDTO result = service.creer(requete(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22)));

        assertThat(result.getStatut()).isEqualTo(StatutDemande.EN_ATTENTE_RH);
    }

    // ---------- validation manager ----------

    @Test
    void approuverManager_parLeManagerDirect() {
        loginAs("MANAGER", 3L, 30L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        assertThat(service.approuverManager(1L).getStatut()).isEqualTo(StatutDemande.EN_ATTENTE_RH);
    }

    @Test
    void approuverManager_parUnAutreManager_estRefuse() {
        loginAs("MANAGER", 4L, 40L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        assertThatThrownBy(() -> service.approuverManager(1L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void approuverManager_surSaPropreDemande_estRefuse() {
        loginAs("MANAGER", 7L, 70L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        assertThatThrownBy(() -> service.approuverManager(1L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void approuverManager_horsDeLEtapeManager_estRefuse() {
        loginAs("MANAGER", 3L, 30L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_RH)));

        assertThatThrownBy(() -> service.approuverManager(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void approuverManager_parLAdministrateur() {
        loginAs("ADMINISTRATEUR", null, 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        assertThat(service.approuverManager(1L).getStatut()).isEqualTo(StatutDemande.EN_ATTENTE_RH);
    }

    // ---------- validation RH ----------

    @Test
    void approuverRh_valideEtPrevientLePointage() {
        loginAs("RH", 5L, 50L);
        DemandeAbsence d = demande(StatutDemande.EN_ATTENTE_RH);
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        DemandeResponseDTO result = service.approuverRh(1L);

        assertThat(result.getStatut()).isEqualTo(StatutDemande.VALIDEE);
        assertThat(d.getValideeLe()).isNotNull();
        assertThat(d.isPointageAJour()).isFalse();
        verify(events).publishEvent(new AbsenceAChangerEvent(1L));
    }

    @Test
    void approuverRh_surSaPropreDemande_estRefuse() {
        loginAs("RH", 7L, 70L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_RH)));

        assertThatThrownBy(() -> service.approuverRh(1L)).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(events);
    }

    // ---------- refus ----------

    @Test
    void refuser_unManagerNePeutPasRefuserALEtapeRh() {
        loginAs("MANAGER", 3L, 30L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_RH)));

        assertThatThrownBy(() -> service.refuser(1L, "non")).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void refuser_parLeManagerDirect() {
        loginAs("MANAGER", 3L, 30L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        DemandeResponseDTO result = service.refuser(1L, " Période chargée ");

        assertThat(result.getStatut()).isEqualTo(StatutDemande.REFUSEE);
        assertThat(result.getMotifDecision()).isEqualTo("Période chargée");
    }

    @Test
    void refuser_uneDemandeDejaValidee_estRefuse() {
        loginAs("RH", 5L, 50L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.VALIDEE)));

        assertThatThrownBy(() -> service.refuser(1L, "non")).isInstanceOf(ConflictException.class);
    }

    // ---------- annulation ----------

    @Test
    void annuler_leDemandeurAnnuleUneDemandeEnAttente() {
        loginAs("EMPLOYE", 7L, 70L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        DemandeResponseDTO result = service.annuler(1L, null);

        assertThat(result.getStatut()).isEqualTo(StatutDemande.ANNULEE);
        verifyNoInteractions(events); // le pointage ne connaissait pas cette demande
    }

    @Test
    void annuler_leDemandeurNePeutPasAnnulerUneDemandeValidee() {
        loginAs("EMPLOYE", 7L, 70L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.VALIDEE)));

        assertThatThrownBy(() -> service.annuler(1L, null)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void annuler_leRhAnnuleUneDemandeValidee_etPrevientLePointage() {
        loginAs("RH", 5L, 50L);
        DemandeAbsence d = demande(StatutDemande.VALIDEE);
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        DemandeResponseDTO result = service.annuler(1L, "Erreur de saisie");

        assertThat(result.getStatut()).isEqualTo(StatutDemande.ANNULEE);
        assertThat(d.isPointageAJour()).isFalse();
        verify(events).publishEvent(new AbsenceAChangerEvent(1L));
    }

    @Test
    void annuler_unAutreEmployeNePeutPasAnnuler() {
        loginAs("EMPLOYE", 8L, 80L);
        when(repository.findById(1L)).thenReturn(Optional.of(demande(StatutDemande.EN_ATTENTE_MANAGER)));

        assertThatThrownBy(() -> service.annuler(1L, null)).isInstanceOf(ForbiddenException.class);
    }
}
