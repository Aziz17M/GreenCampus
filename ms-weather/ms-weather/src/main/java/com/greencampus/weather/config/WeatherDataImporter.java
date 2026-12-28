package com.greencampus.weather.config;

import com.greencampus.weather.model.DailyWeather;
import com.greencampus.weather.repository.DailyWeatherRepository;
import com.greencampus.weather.service.WeatherCsvReader;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Au premier démarrage, charge le CSV en base. Ne fait rien si la ville est déjà présente. */
@Component
public class WeatherDataImporter implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(WeatherDataImporter.class);
    private final DailyWeatherRepository days;
    private final WeatherCsvReader reader;
    private final Resource csv;

    public WeatherDataImporter(DailyWeatherRepository days, WeatherCsvReader reader,
                               @Value("${app.weather.csv}") Resource csv) {
        this.days = days;
        this.reader = reader;
        this.csv = csv;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<DailyWeather> data;
        try (var input = new BufferedReader(new InputStreamReader(csv.getInputStream(), StandardCharsets.UTF_8))) {
            data = reader.read(input);
        }
        if (data.isEmpty() || days.existsByLocation(data.getFirst().getLocation())) return;
        days.saveAll(data);
        log.info("{} jours de météo importés pour {}", data.size(), data.getFirst().getLocation());
    }
}
