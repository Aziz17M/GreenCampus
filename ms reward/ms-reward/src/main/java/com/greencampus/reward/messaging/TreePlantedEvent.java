package com.greencampus.reward.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Evenement publie par ms-campaign sur Kafka lorsqu'un organisateur enregistre des plantations.
 * Contrat minimal : { volunteerId, campaignId, treesPlanted }. Le champ optionnel eventId
 * permet a l'emetteur de fournir lui-meme une cle d'idempotence.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TreePlantedEvent(
        @JsonProperty("volunteerId") Long volunteerId,
        @JsonProperty("campaignId") Long campaignId,
        @JsonProperty("treesPlanted") Integer treesPlanted,
        @JsonProperty("eventId") String eventId) {
}
