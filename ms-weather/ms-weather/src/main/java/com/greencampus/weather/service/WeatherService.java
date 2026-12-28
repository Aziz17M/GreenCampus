package com.greencampus.weather.service;

import com.greencampus.weather.dto.*;
import com.greencampus.weather.exception.ApiException;
import com.greencampus.weather.model.*;
import com.greencampus.weather.repository.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class WeatherService {
    private final DailyWeatherRepository days;
    private final WeatherRuleRepository rules;
    private final SeasonalAnalyzer analyzer;
    private final String location;
    private final int windowDays;

    public WeatherService(DailyWeatherRepository days, WeatherRuleRepository rules, SeasonalAnalyzer analyzer,
                          @Value("${app.weather.location}") String location,
                          @Value("${app.weather.window-days}") int windowDays) {
        this.days = days;
        this.rules = rules;
        this.analyzer = analyzer;
        this.location = location;
        this.windowDays = windowDays;
    }

    public List<DailyWeather> findDays(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "'from' doit précéder 'to'");
        return days.findByLocationAndDateBetweenOrderByDate(location, from, to);
    }

    public List<MonthScore> bestMonths() {
        return analyzer.bestMonths(days.findByLocationOrderByDate(location), getRule());
    }

    public SeasonalAdvice adviseDate(LocalDate date) {
        return analyzer.analyze(days.findByLocationOrderByDate(location), date, windowDays, getRule())
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Aucune donnée météo pour " + location + " à cette période"));
    }

    public WeatherRule getRule() {
        return rules.findById(WeatherRule.ID).orElseGet(WeatherRule::new);
    }

    public WeatherRule updateRule(RuleRequest r) {
        if (r.minTemperature() >= r.maxTemperature()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La température minimale doit être inférieure à la maximale");
        }
        return rules.save(new WeatherRule(r.minTemperature(), r.maxTemperature(), r.maxRainMm(), r.maxWindKmh()));
    }
}
