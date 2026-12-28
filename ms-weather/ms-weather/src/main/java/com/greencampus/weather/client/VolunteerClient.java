package com.greencampus.weather.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-volunteer", url = "${ms-volunteer.url:}")
public interface VolunteerClient {
    @GetMapping("/volunteers/{id}/registrations")
    List<RegistrationDto> getRegistrations(@PathVariable("id") Long id);
}
