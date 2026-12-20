package com.example.leave_service.client;

import com.example.leave_service.entity.DemandeAbsence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * Informe attendance-service des absences validées ou annulées (endpoints internes, idempotents) :
 *  - PUT    /internal/absences/{demandeId}  {employeId, dateDebut, dateFin, type, valorisee}
 *  - DELETE /internal/absences/{demandeId}
 * Toute exception remonte à l'appelant : AbsenceSyncService la mémorise et réessaiera.
 */
@Component
public class AttendanceClient {

    private final RestClient restClient;
    private final String internalKey;

    public AttendanceClient(@Value("${attendance-service.base-url}") String baseUrl,
                            @Value("${internal.api-key}") String internalKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.internalKey = internalKey;
    }

    public void publier(DemandeAbsence d) {
        restClient.put()
                .uri("/internal/absences/{id}", d.getIdDemande())
                .header("X-Internal-Key", internalKey)
                .body(Map.of(
                        "employeId", d.getEmployeId(),
                        "dateDebut", d.getDateDebut().toString(),
                        "dateFin", d.getDateFin().toString(),
                        "type", d.getType().name(),
                        "valorisee", d.getType().isValorisee()))
                .retrieve()
                .toBodilessEntity();
    }

    public void annuler(Long idDemande) {
        try {
            restClient.delete()
                    .uri("/internal/absences/{id}", idDemande)
                    .header("X-Internal-Key", internalKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // jamais reçue par attendance-service : rien à annuler
        }
    }
}
