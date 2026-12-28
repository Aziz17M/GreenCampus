package com.greencampus.volunteer.web;

import com.greencampus.volunteer.dto.RegistrationRequest;
import com.greencampus.volunteer.dto.VolunteerRequest;
import com.greencampus.volunteer.model.Registration;
import com.greencampus.volunteer.model.Volunteer;
import com.greencampus.volunteer.service.RegistrationService;
import com.greencampus.volunteer.service.VolunteerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class VolunteerController {
    private final VolunteerService volunteerService;
    private final RegistrationService registrationService;

    public VolunteerController(VolunteerService volunteerService, RegistrationService registrationService) {
        this.volunteerService = volunteerService;
        this.registrationService = registrationService;
    }

    @PostMapping("/volunteers")
    @ResponseStatus(HttpStatus.CREATED)
    public Volunteer create(@Valid @RequestBody VolunteerRequest request) {
        return volunteerService.create(request);
    }

    @GetMapping("/volunteers/{id}")
    public Volunteer get(@PathVariable Long id) {
        return volunteerService.get(id);
    }

    @PostMapping("/volunteers/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public Registration register(@PathVariable Long id, @Valid @RequestBody RegistrationRequest request) {
        return registrationService.register(id, request.campaignId());
    }

    @GetMapping("/volunteers/{id}/registrations")
    public List<Registration> registrations(@PathVariable Long id) {
        return registrationService.findByVolunteer(id);
    }

    @DeleteMapping("/registrations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        registrationService.cancel(id);
    }
}
