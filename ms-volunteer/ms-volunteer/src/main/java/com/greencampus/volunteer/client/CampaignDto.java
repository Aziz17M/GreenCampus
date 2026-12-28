package com.greencampus.volunteer.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Contrat attendu de ms-campaign : GET /campaigns/{id}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CampaignDto(
        Long id,
        @JsonAlias("statut") String status,
        @JsonAlias({"placesMax", "maxParticipants"}) Integer maxPlaces) {

    public boolean isOpen() {
        return "OPEN".equalsIgnoreCase(status) || "OUVERTE".equalsIgnoreCase(status);
    }
}
