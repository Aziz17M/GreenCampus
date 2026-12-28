package com.greencampus.weather.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record RuleRequest(
        @NotNull Double minTemperature,
        @NotNull Double maxTemperature,
        @NotNull @PositiveOrZero Double maxRainMm,
        @NotNull @PositiveOrZero Double maxWindKmh) {}
