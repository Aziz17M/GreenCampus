package com.greencampus.weather.repository;

import com.greencampus.weather.model.WeatherRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherRuleRepository extends JpaRepository<WeatherRule, Long> {}
