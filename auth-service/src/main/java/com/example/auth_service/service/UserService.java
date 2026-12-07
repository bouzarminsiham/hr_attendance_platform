package com.example.auth_service.service;

import com.example.auth_service.dto.CreateUserRequest;
import com.example.auth_service.dto.UserResponse;
import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.exception.EmailAlreadyExistsException;
import com.example.auth_service.exception.EmployeAlreadyLinkedException;
import com.example.auth_service.exception.InvalidCredentialsException;
import com.example.auth_service.exception.UserNotFoundException;
import com.example.auth_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * ADMINISTRATEUR et RH peuvent créer des comptes, mais seul un ADMINISTRATEUR peut créer un ADMINISTRATEUR.
     * Si aucun mot de passe n'est fourni, un mot de passe temporaire est généré et renvoyé une seule fois.
     */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (request.roleUser() == RoleUser.ADMINISTRATEUR && !currentUserHasRole(RoleUser.ADMINISTRATEUR)) {
            throw new AccessDeniedException("Seul un administrateur peut créer un administrateur");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("Un compte existe déjà avec cet email");
        }
        if (request.employeId() != null && userRepository.findByEmployeId(request.employeId()).isPresent()) {
            throw new EmployeAlreadyLinkedException("Un compte existe déjà pour cet employé");
        }

        boolean motDePasseFourni = request.password() != null && !request.password().isBlank();
        String motDePasseClair = motDePasseFourni ? request.password() : genererMotDePasseTemporaire();

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(motDePasseClair))
                .roleUser(request.roleUser())
                .employeId(request.employeId())
                .actif(true)
                .doitChangerMotDePasse(!motDePasseFourni)
                .build();

        User saved = userRepository.save(user);
        return toResponse(saved, motDePasseFourni ? null : motDePasseClair);
    }

    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(u -> toResponse(u, null)).toList();
    }

    public UserResponse getCurrentUser() {
        User user = userRepository.findByEmail(getCurrentUserEmail())
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));
        return toResponse(user, null);
    }

    @Transactional
    public UserResponse updateRole(Long id, RoleUser newRole) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));
        user.setRoleUser(newRole);
        return toResponse(user, null); // entité managée : flush automatique
    }

    @Transactional
    public void setActif(Long id, boolean actif) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Utilisateur introuvable"));
        appliquerStatut(user, actif);
    }

    @Transactional
    public void setActifByEmployeId(Long employeId, boolean actif) {
        User user = userRepository.findByEmployeId(employeId)
                .orElseThrow(() -> new UserNotFoundException("Aucun compte lié à l'employé " + employeId));
        appliquerStatut(user, actif);
    }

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

    // un RH ne peut pas activer / désactiver le compte d'un administrateur
    private void appliquerStatut(User user, boolean actif) {
        if (user.getRoleUser() == RoleUser.ADMINISTRATEUR && !currentUserHasRole(RoleUser.ADMINISTRATEUR)) {
            throw new AccessDeniedException("Action réservée à un administrateur");
        }
        user.setActif(actif);
    }

    private boolean currentUserHasRole(RoleUser role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name()));
    }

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

    private UserResponse toResponse(User user, String motDePasseTemporaire) {
        return new UserResponse(
                user.getIdUser(),
                user.getEmail(),
                user.getRoleUser(),
                user.isActif(),
                user.getCreationDate(),
                user.getEmployeId(),
                motDePasseTemporaire
        );
    }
}
