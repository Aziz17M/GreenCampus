package com.greencampus.weather.client;

import com.greencampus.weather.exception.ApiException;
import feign.FeignException;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Appels à ms-campaign et ms-volunteer, chacun protégé par son Circuit Breaker. */
@Component
public class PartnerGateway {
    private final CampaignClient campaigns;
    private final VolunteerClient volunteers;
    private final CircuitBreakerFactory<?, ?> factory;

    public PartnerGateway(CampaignClient campaigns, VolunteerClient volunteers, CircuitBreakerFactory<?, ?> factory) {
        this.campaigns = campaigns;
        this.volunteers = volunteers;
        this.factory = factory;
    }

    public CampaignDto getCampaign(Long id) {
        return call("ms-campaign", () -> campaigns.getCampaign(id),
                "Campagne " + id + " introuvable", "Service campagnes momentanément indisponible");
    }

    public List<RegistrationDto> getRegistrations(Long volunteerId) {
        return call("ms-volunteer", () -> volunteers.getRegistrations(volunteerId),
                "Bénévole " + volunteerId + " introuvable", "Service bénévoles momentanément indisponible");
    }

    private <T> T call(String service, Supplier<T> request, String notFound, String unavailable) {
        return factory.create(service).run(request, error -> {
            if (error instanceof FeignException.NotFound) {
                throw new ApiException(HttpStatus.NOT_FOUND, notFound);
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, unavailable);
        });
    }
}
