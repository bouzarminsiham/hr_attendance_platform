package com.example.auth_service.config;

import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import com.example.auth_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crée le premier administrateur au démarrage (sinon personne ne pourrait créer de compte).
 * Activé uniquement si ADMIN_EMAIL et ADMIN_PASSWORD sont renseignés ; sans effet si le compte existe déjà.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.initial.email:}")
    private String email;

    @Value("${admin.initial.password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            return;
        }
        if (password.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD doit contenir au moins 8 caractères");
        }
        if (userRepository.existsByEmail(email)) {
            return;
        }
        userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .roleUser(RoleUser.ADMINISTRATEUR)
                .actif(true)
                .doitChangerMotDePasse(true)
                .build());
        log.info("Administrateur initial créé : {}", email);
    }
}
