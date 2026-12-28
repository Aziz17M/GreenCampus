package com.greencampus.weather.service;

import com.greencampus.weather.dto.MonthScore;
import com.greencampus.weather.dto.SeasonalAdvice;
import com.greencampus.weather.model.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Component;

/** Calculs purs, sans base ni réseau : faciles à tester. */
@Component
public class SeasonalAnalyzer {

    /** Compare une date aux mêmes jours des années passées, à windowDays jours près. */
    public Optional<SeasonalAdvice> analyze(List<DailyWeather> history, LocalDate date, int windowDays, WeatherRule rule) {
        List<DailyWeather> similar = history.stream()
                .filter(day -> isSameSeason(day.getDate(), date, windowDays)).toList();
        if (similar.isEmpty()) return Optional.empty();

        Map<Risk, Integer> counts = new EnumMap<>(Risk.class);
        int favorable = 0;
        for (DailyWeather day : similar) {
            Set<Risk> risks = rule.risksOf(day);
            if (risks.isEmpty()) favorable++;
            risks.forEach(risk -> counts.merge(risk, 1, Integer::sum));
        }
        Risk mainRisk = Risk.AUCUN;
        for (var entry : counts.entrySet()) {
            if (entry.getValue() > counts.getOrDefault(mainRisk, 0)) mainRisk = entry.getKey();
        }
        int rate = percent(favorable, similar.size());
        return Optional.of(new SeasonalAdvice(date, rate, AdviceLevel.of(rate), mainRisk, similar.size()));
    }

    public List<MonthScore> bestMonths(List<DailyWeather> history, WeatherRule rule) {
        int[] favorable = new int[13], total = new int[13];
        for (DailyWeather day : history) {
            int month = day.getDate().getMonthValue();
            total[month]++;
            if (rule.risksOf(day).isEmpty()) favorable[month]++;
        }
        List<MonthScore> scores = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            if (total[m] > 0) scores.add(new MonthScore(m, favorable[m], total[m], percent(favorable[m], total[m])));
        }
        scores.sort(Comparator.comparingInt(MonthScore::favorableRate).reversed());
        return scores;
    }

    // On teste aussi les années voisines : le 2 janvier est proche du 30 décembre
    private static boolean isSameSeason(LocalDate day, LocalDate target, int windowDays) {
        for (int year = day.getYear() - 1; year <= day.getYear() + 1; year++) {
            if (Math.abs(ChronoUnit.DAYS.between(target.withYear(year), day)) <= windowDays) return true;
        }
        return false;
    }

    private static int percent(int part, int total) { return Math.round(100f * part / total); }
}
