package com.greencampus.weather.repository;

import com.greencampus.weather.model.DailyWeather;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyWeatherRepository extends JpaRepository<DailyWeather, Long> {
    boolean existsByLocation(String location);
    List<DailyWeather> findByLocationOrderByDate(String location);
    List<DailyWeather> findByLocationAndDateBetweenOrderByDate(String location, LocalDate from, LocalDate to);
}
