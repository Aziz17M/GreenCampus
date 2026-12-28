package com.greencampus.weather.model;

import jakarta.persistence.*;
import java.util.EnumSet;
import java.util.Set;

/** Seuils de plantation. Une seule ligne en base (id = 1), modifiable par l'API. */
@Entity
public class WeatherRule {
    public static final Long ID = 1L;

    @Id
    private Long id = ID;
    private double minTemperature = 0;
    private double maxTemperature = 30;
    private double maxRainMm = 10;
    private double maxWindKmh = 40;

    public WeatherRule() {}

    public WeatherRule(double minTemperature, double maxTemperature, double maxRainMm, double maxWindKmh) {
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.maxRainMm = maxRainMm;
        this.maxWindKmh = maxWindKmh;
    }

    /** Risques présents ce jour-là. Un ensemble vide veut dire : jour favorable. */
    public Set<Risk> risksOf(DailyWeather day) {
        Set<Risk> risks = EnumSet.noneOf(Risk.class);
        if (day.getMinTemperature() < minTemperature) risks.add(Risk.GEL);
        if (day.getMaxTemperature() > maxTemperature) risks.add(Risk.CHALEUR);
        if (day.getRainMm() > maxRainMm) risks.add(Risk.PLUIE);
        if (day.getSnowCm() > 0) risks.add(Risk.NEIGE);
        if (day.getMaxWindKmh() > maxWindKmh) risks.add(Risk.VENT);
        return risks;
    }

    public double getMinTemperature() { return minTemperature; }
    public double getMaxTemperature() { return maxTemperature; }
    public double getMaxRainMm() { return maxRainMm; }
    public double getMaxWindKmh() { return maxWindKmh; }
}
