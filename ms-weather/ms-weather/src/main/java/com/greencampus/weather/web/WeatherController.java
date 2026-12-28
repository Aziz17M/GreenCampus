package com.greencampus.weather.web;

import com.greencampus.weather.dto.*;
import com.greencampus.weather.model.DailyWeather;
import com.greencampus.weather.model.WeatherRule;
import com.greencampus.weather.service.AdviceService;
import com.greencampus.weather.service.WeatherService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/weather")
public class WeatherController {
    private final WeatherService weather;
    private final AdviceService advices;

    public WeatherController(WeatherService weather, AdviceService advices) {
        this.weather = weather;
        this.advices = advices;
    }

    @GetMapping("/days")
    public List<DailyWeather> days(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return weather.findDays(from, to);
    }

    @GetMapping("/best-months")
    public List<MonthScore> bestMonths() { return weather.bestMonths(); }

    @GetMapping("/advice")
    public SeasonalAdvice adviseDate(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return weather.adviseDate(date);
    }

    @GetMapping("/campaigns/{id}/advice")
    public CampaignAdviceResponse adviseCampaign(@PathVariable("id") Long id) { return advices.adviseCampaign(id); }

    @GetMapping("/volunteers/{id}/advice")
    public List<VolunteerAdviceItem> adviseVolunteer(@PathVariable("id") Long id) { return advices.adviseVolunteer(id); }

    @GetMapping("/rules")
    public WeatherRule rules() { return weather.getRule(); }

    @PutMapping("/rules")
    public WeatherRule updateRules(@Valid @RequestBody RuleRequest request) { return weather.updateRule(request); }
}
