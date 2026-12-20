package com.example.leave_service.client;

import com.example.leave_service.exception.NotFoundException;
import com.example.leave_service.exception.ServiceIndisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

/** Appelle l'endpoint interne d'employee-service (clé X-Internal-Key). */
@Component
public class EmployeServiceClient {

    private final RestClient restClient;
    private final String internalKey;

    public EmployeServiceClient(@Value("${employee-service.base-url}") String baseUrl,
                                @Value("${internal.api-key}") String internalKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.internalKey = internalKey;
    }

    public EmployeInfo getEmploye(Long id) {
        try {
            EmployeInfo info = restClient.get()
                    .uri("/internal/employes/{id}", id)
                    .header("X-Internal-Key", internalKey)
                    .retrieve()
                    .body(EmployeInfo.class);
            if (info == null) {
                throw new NotFoundException("Employé introuvable : " + id);
            }
            return info;
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Employé introuvable : " + id);
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException("Le service des employés est indisponible, réessayez plus tard");
        }
    }
}
