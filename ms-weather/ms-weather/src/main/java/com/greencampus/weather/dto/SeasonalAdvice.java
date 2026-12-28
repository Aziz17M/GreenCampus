package com.greencampus.weather.dto;

import com.greencampus.weather.model.AdviceLevel;
import com.greencampus.weather.model.Risk;
import java.time.LocalDate;

/** Indice saisonnier (et non une prévision) pour une date. */
public record SeasonalAdvice(LocalDate date, int favorableRate, AdviceLevel level, Risk mainRisk, int basedOnDays) {}
