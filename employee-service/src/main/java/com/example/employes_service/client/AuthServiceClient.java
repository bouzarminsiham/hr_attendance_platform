package com.example.employes_service.client;

import com.example.employes_service.exception.CompteUtilisateurException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/**
 * Appels vers les endpoints INTERNES d'auth-service (clé X-Internal-Key, pas de JWT relayé).
 *  - POST  /internal/users                                  {email, roleUser, employeId}
 *  - PATCH /internal/users/by-employe/{employeId}/status    {actif}
 */
@Component
public class AuthServiceClient {

    private static final String KEY_HEADER = "X-Internal-Key";

    private final RestClient restClient;
    private final String internalKey;

    public AuthServiceClient(@Value("${auth-service.base-url}") String baseUrl,
                             @Value("${internal.api-key}") String internalKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.internalKey = internalKey;
    }

    /** auth-service génère le mot de passe temporaire et l'envoie par email. */
    public void creerCompte(String email, String roleUser, Long employeId) {
        try {
            restClient.post()
                    .uri("/internal/users")
                    .header(KEY_HEADER, internalKey)
                    .body(Map.of("email", email, "roleUser", roleUser, "employeId", employeId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw convertir("création du compte", e);
        }
    }

    public void changerStatut(Long employeId, boolean actif) {
        try {
            restClient.patch()
                    .uri("/internal/users/by-employe/{employeId}/status", employeId)
                    .header(KEY_HEADER, internalKey)
                    .body(Map.of("actif", actif))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw convertir("changement de statut du compte", e);
        }
    }

    private CompteUtilisateurException convertir(String action, RestClientException e) {
        if (e instanceof HttpClientErrorException http && http.getStatusCode().value() == 409) {
            return new CompteUtilisateurException(
                    "Un compte existe déjà avec cet email ou pour cet employé", 409);
        }
        return new CompteUtilisateurException(
                "Échec de la " + action + " : service d'authentification indisponible ou en erreur", 502);
    }
}
