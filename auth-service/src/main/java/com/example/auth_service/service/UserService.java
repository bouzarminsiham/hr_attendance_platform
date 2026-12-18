package com.example.auth_service.service;

import com.example.auth_service.dto.CreateAdminRequest;
import com.example.auth_service.dto.CreateEmployeAccountRequest;
import com.example.auth_service.dto.UserResponse;
import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.exception.*;
import com.example.auth_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

/**
 * Deux types de comptes, chacun géré à un seul endroit :
 *  - compte EMPLOYÉ (employeId renseigné) : créé, activé et désactivé uniquement par employee-service (endpoints internes) ;
 *  - compte ADMINISTRATEUR (sans employé) : géré ici par un ADMINISTRATEUR.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    // ---------- création ----------

    @Transactional
    public UserResponse createAdministrateur(CreateAdminRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("Un compte existe déjà avec cet email");
        }
        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roleUser(RoleUser.ADMINISTRATEUR)
                .actif(true)
                .doitChangerMotDePasse(false)
                .build();
        return toResponse(userRepository.save(user));
    }

    /** Appelé par employee-service : mot de passe généré, envoyé par email après validation de la transaction. */
    @Transactional
    public UserResponse createCompteEmploye(CreateEmployeAccountRequest request) {
        if (request.roleUser() == RoleUser.ADMINISTRATEUR) {
            throw new InvalidRequestException("Un compte lié à un employé ne peut pas être ADMINISTRATEUR");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("Un compte existe déjà avec cet email");
        }
        if (userRepository.findByEmployeId(request.employeId()).isPresent()) {
            throw new EmployeAlreadyLinkedException("Un compte existe déjà pour cet employé");
        }

        String motDePasse = genererMotDePasseTemporaire();
        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(motDePasse))
                .roleUser(request.roleUser())
                .employeId(request.employeId())
                .actif(true)
                .doitChangerMotDePasse(true)
                .build();
        User saved = userRepository.save(user);

        events.publishEvent(new CompteCreeEvent(saved.getEmail(), motDePasse));
        return toResponse(saved);
    }

    // ---------- lecture ----------

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        User user = userRepository.findByEmail(getCurrentUserEmail())
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));
        return toResponse(user);
    }

    // ---------- rôle ----------

    @Transactional
    public UserResponse updateRole(Long id, RoleUser newRole) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));

        if (user.getEmployeId() == null) {
            throw new ConflictException("Le rôle d'un compte administrateur (sans employé) ne peut pas être modifié");
        }
        if (newRole == RoleUser.ADMINISTRATEUR) {
            throw new InvalidRequestException("Un compte lié à un employé ne peut pas devenir ADMINISTRATEUR");
        }
        user.setRoleUser(newRole);
        return toResponse(user); // entité managée : flush automatique
    }

    // ---------- activation / désactivation ----------

    /** Comptes administrateur uniquement : un compte lié à un employé se gère via employee-service. */
    @Transactional
    public void setActif(Long id, boolean actif) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));

        if (user.getEmployeId() != null) {
            throw new ConflictException(
                    "Ce compte est lié à un employé : son statut se modifie via la fiche employé (employee-service)");
        }
        if (!actif && user.getEmail().equals(getCurrentUserEmail())) {
            throw new ConflictException("Vous ne pouvez pas désactiver votre propre compte");
        }
        user.setActif(actif);
    }

    /** Appelé par employee-service. */
    @Transactional
    public void setActifByEmployeId(Long employeId, boolean actif) {
        User user = userRepository.findByEmployeId(employeId)
                .orElseThrow(() -> new UserNotFoundException("Aucun compte lié à l'employé " + employeId));
        user.setActif(actif);
    }

    // ---------- mot de passe ----------

    @Transactional
    public void changerMotDePasse(String ancien, String nouveau) {
        User user = userRepository.findByEmail(getCurrentUserEmail())
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));

        if (!passwordEncoder.matches(ancien, user.getPasswordHash())) {
            throw new InvalidCredentialsException("Ancien mot de passe incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(nouveau));
        user.setDoitChangerMotDePasse(false);
    }

    // ---------- utilitaires ----------

    private String getCurrentUserEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName(); // subject du JWT = email
    }

    private String genererMotDePasseTemporaire() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getIdUser(),
                user.getEmail(),
                user.getRoleUser(),
                user.isActif(),
                user.getCreationDate(),
                user.getEmployeId()
        );
    }
}
