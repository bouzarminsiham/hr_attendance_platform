package com.example.document_service.client;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.document_service.exception.NotFoundException;
import com.example.document_service.exception.ServiceIndisponibleException;

@Component
public class EmployeeClient {

    private final RestClient restClient;
    private final String cle;

    public EmployeeClient(@Value("${employee-service.base-url}") String url,
                          @Value("${internal.api-key}") String cle) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.cle = cle;
    }

    public void verifierExiste(Long employeId) {
        try {
            restClient.get().uri("/internal/employes/{id}", employeId)
                    .header("X-Internal-Key", cle)
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Employé introuvable");
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException("employee-service indisponible");
        }
    }
}