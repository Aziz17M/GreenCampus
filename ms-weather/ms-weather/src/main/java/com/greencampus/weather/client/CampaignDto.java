package com.greencampus.weather.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;

/** Champs utilisés dans la réponse de ms-campaign : GET /campaigns/{id}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CampaignDto(Long id, String title, LocalDate date, String status) {}
