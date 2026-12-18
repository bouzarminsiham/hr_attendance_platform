package com.example.auth_service.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie les identifiants d'un nouveau compte. L'envoi a lieu APRÈS validation de la transaction et en
 * arrière-plan : un SMTP lent ou en panne ne bloque ni n'annule la création du compte.
 */
@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.enabled:true}") boolean enabled,
                        @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void envoyerIdentifiants(CompteCreeEvent event) {
        if (!enabled) {
            // développement uniquement (MAIL_ENABLED=false) : sans SMTP, le mot de passe est écrit dans les logs
            log.warn("[MAIL DÉSACTIVÉ] Compte {} : mot de passe temporaire = {}", event.email(), event.motDePasseTemporaire());
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(event.email());
            message.setSubject("Votre compte sur la plateforme RH");
            message.setText("""
                    Bonjour,

                    Un compte a été créé pour vous sur la plateforme RH.

                    Identifiant : %s
                    Mot de passe temporaire : %s

                    Vous devrez changer ce mot de passe lors de votre première connexion.
                    """.formatted(event.email(), event.motDePasseTemporaire()));
            mailSender.send(message);
            log.info("Identifiants envoyés à {}", event.email());
        } catch (MailException e) {
            log.error("Échec de l'envoi des identifiants à {} : le compte existe mais l'employé ne l'a pas reçu", event.email(), e);
        }
    }
}
