package com.microservice.booking_service.client;

import com.microservice.booking_service.exception.ServiceUnavailableException;
import java.time.Duration;
import java.util.Optional;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

@Component
public class ServiceClient {
    private final RestClient users;
    private final RestClient resources;

    public ServiceClient(@LoadBalanced RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        users = builder.clone().requestFactory(factory).baseUrl("http://user-service").build();
        resources = builder.clone().requestFactory(factory).baseUrl("http://resource-service").build();
    }

    public boolean userExists(Long id) {
        return find(users, "/api/users/{id}", id, UserData.class).isPresent();
    }

    public Optional<ResourceData> findResource(Long id) {
        return find(resources, "/api/resources/{id}", id, ResourceData.class);
    }

    private <T> Optional<T> find(RestClient client, String path, Long id, Class<T> type) {
        try {
            return Optional.ofNullable(client.get().uri(path, id).retrieve().body(type));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException | IllegalStateException e) {
            throw new ServiceUnavailableException("Servicio dependiente no disponible");
        }
    }

    public record UserData(Long id) {}

    public record ResourceData(Long id, String status) {
        public boolean isAvailable() {
            return "DISPONIBLE".equals(status);
        }
    }
}
