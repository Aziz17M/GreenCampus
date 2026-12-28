package com.greencampus.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.greencampus.weather.service.WeatherCsvReader;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class WeatherCsvReaderTest {
    @Test
    void resumeLeFichierReelParJour() throws Exception {
        try (var in = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/data/weather.csv"), StandardCharsets.UTF_8))) {
            var days = new WeatherCsvReader().read(in);
            assertEquals(717, days.size());
            assertEquals("Bâle", days.getFirst().getLocation());
            assertEquals("2025-01-01", days.getFirst().getDate().toString());
            assertEquals(8.510245, days.getFirst().getMaxTemperature(), 1e-6);
        }
    }
}
