package com.greencampus.weather.service;

import com.greencampus.weather.model.DailyWeather;
import java.io.BufferedReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Component;

/**
 * Lit un export horaire meteoblue et le résume par jour.
 * Les colonnes sont retrouvées par leur nom ("variable") et leur niveau ("level"), pas par leur position.
 */
@Component
public class WeatherCsvReader {

    public List<DailyWeather> read(BufferedReader reader) throws IOException {
        String[] locations = null, variables = null, levels = null;
        String line;
        while ((line = reader.readLine()) != null) {
            String[] cells = line.replace("\uFEFF", "").split(";", -1);
            if (cells[0].equals("location")) locations = cells;
            if (cells[0].equals("variable")) variables = cells;
            if (cells[0].equals("level")) levels = cells;
            if (cells[0].equals("timestamp")) break;
        }
        if (line == null || locations == null || variables == null || levels == null) {
            throw new IOException("En-tête meteoblue non reconnu");
        }
        int temperature = column(variables, levels, "Temperature", "2 m");
        int rain = column(variables, levels, "Precipitation Total", "");
        int snow = column(variables, levels, "Snowfall Amount", "");
        int wind = column(variables, levels, "Wind Speed", "10 m");

        Map<LocalDate, DayBuilder> days = new TreeMap<>();
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) continue;
            String[] c = line.split(";", -1);
            LocalDate date = LocalDate.parse(c[0].substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
            days.computeIfAbsent(date, d -> new DayBuilder()).add(Double.parseDouble(c[temperature]),
                    Double.parseDouble(c[rain]), Double.parseDouble(c[snow]), Double.parseDouble(c[wind]));
        }
        String location = locations[temperature];
        List<DailyWeather> result = new ArrayList<>();
        days.forEach((date, d) -> result.add(new DailyWeather(location, date, d.min, d.max, d.rain, d.snow, d.wind)));
        return result;
    }

    private static int column(String[] variables, String[] levels, String name, String level) throws IOException {
        for (int i = 1; i < variables.length; i++) {
            if (variables[i].equals(name) && levels[i].startsWith(level)) return i;
        }
        throw new IOException("Colonne absente du CSV : " + name);
    }

    private static class DayBuilder {
        double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY, rain, snow, wind;

        void add(double temperature, double rainMm, double snowCm, double windKmh) {
            min = Math.min(min, temperature);
            max = Math.max(max, temperature);
            rain += rainMm;
            snow += snowCm;
            wind = Math.max(wind, windKmh);
        }
    }
}
