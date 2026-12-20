package com.example.attendance_service.client;

import com.example.attendance_service.exception.NotFoundException;
import com.example.attendance_service.exception.ServiceIndisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;

/** Appelle les endpoints internes d'employee-service (clé X-Internal-Key). */
@Component
public class EmployeServiceClient {

    private static final String KEY_HEADER = "X-Internal-Key";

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

    public EmployeInterne getEmploye(Long id) {
        try {
            EmployeInterne info = restClient.get().uri("/internal/employes/{id}", id)
                    .header(KEY_HEADER, internalKey).retrieve().body(EmployeInterne.class);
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

    /** Ids des employés actifs (clôture nocturne). */
    public List<Long> listerActifs() {
        try {
            List<Long> ids = restClient.get().uri("/internal/employes/actifs")
                    .header(KEY_HEADER, internalKey).retrieve()
                    .body(new ParameterizedTypeReference<List<Long>>() { });
            return ids == null ? List.of() : ids;
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException("Le service des employés est indisponible, réessayez plus tard");
        }
    }
}
