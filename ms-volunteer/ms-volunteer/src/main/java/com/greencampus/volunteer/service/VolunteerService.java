package com.greencampus.volunteer.service;

import com.greencampus.volunteer.dto.VolunteerRequest;
import com.greencampus.volunteer.exception.ApiException;
import com.greencampus.volunteer.model.Volunteer;
import com.greencampus.volunteer.repository.VolunteerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class VolunteerService {
    private final VolunteerRepository volunteers;

    public VolunteerService(VolunteerRepository volunteers) {
        this.volunteers = volunteers;
    }

    public Volunteer create(VolunteerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (volunteers.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        return volunteers.save(new Volunteer(request.firstName(), request.lastName(), email));
    }

    public Volunteer get(Long id) {
        return volunteers.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bénévole " + id + " introuvable"));
    }
}
