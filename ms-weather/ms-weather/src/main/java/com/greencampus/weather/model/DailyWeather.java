package com.greencampus.weather.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Résumé d'une journée, calculé à partir des mesures horaires du CSV. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"location", "weather_date"}))
public class DailyWeather {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String location;
    @Column(name = "weather_date", nullable = false)
    private LocalDate date;
    private double minTemperature;
    private double maxTemperature;
    private double rainMm;
    private double snowCm;
    private double maxWindKmh;

    protected DailyWeather() {}

    public DailyWeather(String location, LocalDate date, double minTemperature, double maxTemperature,
                        double rainMm, double snowCm, double maxWindKmh) {
        this.location = location;
        this.date = date;
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.rainMm = rainMm;
        this.snowCm = snowCm;
        this.maxWindKmh = maxWindKmh;
    }

    public Long getId() { return id; }
    public String getLocation() { return location; }
    public LocalDate getDate() { return date; }
    public double getMinTemperature() { return minTemperature; }
    public double getMaxTemperature() { return maxTemperature; }
    public double getRainMm() { return rainMm; }
    public double getSnowCm() { return snowCm; }
    public double getMaxWindKmh() { return maxWindKmh; }
}
