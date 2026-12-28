package com.greencampus.volunteer.repository;

import com.greencampus.volunteer.model.Volunteer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {
    boolean existsByEmail(String email);
}
