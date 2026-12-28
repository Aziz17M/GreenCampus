package com.greencampus.volunteer.client;

import com.greencampus.volunteer.exception.ApiException;
import feign.FeignException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Appel à ms-campaign protégé par un Circuit Breaker. */
@Component
public class CampaignGateway {
    private final CampaignClient client;
    private final CircuitBreakerFactory<?, ?> factory;

    public CampaignGateway(CampaignClient client, CircuitBreakerFactory<?, ?> factory) {
        this.client = client;
        this.factory = factory;
    }

    public CampaignDto getCampaign(Long id) {
        return factory.create("ms-campaign").run(() -> client.getCampaign(id), error -> fallback(id, error));
    }

    private CampaignDto fallback(Long id, Throwable error) {
        if (error instanceof FeignException.NotFound) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Campagne " + id + " introuvable");
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Service campagnes momentanément indisponible");
    }
}
