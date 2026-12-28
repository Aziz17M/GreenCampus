package com.greencampus.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.greencampus.weather.model.*;
import com.greencampus.weather.service.SeasonalAnalyzer;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeasonalAnalyzerTest {
    private final SeasonalAnalyzer analyzer = new SeasonalAnalyzer();
    private final WeatherRule rule = new WeatherRule();

    private static DailyWeather day(String date, double min, double max, double rain) {
        return new DailyWeather("Test", LocalDate.parse(date), min, max, rain, 0, 10);
    }

    @Test
    void calculeLeTauxEtLeRisquePrincipal() {
        var history = List.of(day("2025-04-08", 5, 15, 0), day("2025-04-09", 5, 15, 20),
                day("2026-04-10", 5, 15, 0), day("2026-04-11", 5, 15, 0), day("2025-07-01", 20, 35, 0));
        var advice = analyzer.analyze(history, LocalDate.parse("2027-04-10"), 7, rule).orElseThrow();
        assertEquals(4, advice.basedOnDays());
        assertEquals(75, advice.favorableRate());
        assertEquals(AdviceLevel.FAVORABLE, advice.level());
        assertEquals(Risk.PLUIE, advice.mainRisk());
    }

    @Test
    void relieDecembreEtJanvier() {
        var history = List.of(day("2025-12-30", -3, 2, 0));
        var advice = analyzer.analyze(history, LocalDate.parse("2027-01-02"), 7, rule).orElseThrow();
        assertEquals(Risk.GEL, advice.mainRisk());
        assertEquals(AdviceLevel.DEFAVORABLE, advice.level());
    }

    @Test
    void neDonneRienSansDonnees() {
        assertTrue(analyzer.analyze(List.of(), LocalDate.parse("2027-01-02"), 7, rule).isEmpty());
    }
}
