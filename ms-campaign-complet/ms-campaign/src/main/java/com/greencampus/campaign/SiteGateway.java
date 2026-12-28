package com.greencampus.campaign;

import feign.FeignException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SiteGateway {
    private final SiteClient client;
    private final CircuitBreakerFactory<?, ?> breakers;

    public SiteGateway(SiteClient client, CircuitBreakerFactory<?, ?> breakers) {
        this.client = client; this.breakers = breakers;
    }

    public SiteClient.SiteDto getSite(Long id) {
        return breakers.create("ms-site").run(() -> client.getSite(id), this::fallback);
    }

    private SiteClient.SiteDto fallback(Throwable cause) {
        if (cause instanceof FeignException.NotFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Site introuvable");
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service sites momentanément indisponible");
    }
}
