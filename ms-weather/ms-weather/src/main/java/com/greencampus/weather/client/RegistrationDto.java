package com.greencampus.weather.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Champs utilisés dans la réponse de ms-volunteer : GET /volunteers/{id}/registrations. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RegistrationDto(Long id, Long campaignId, String status) {
    public boolean isActive() { return "ACTIVE".equals(status); }
}
