package com.greencampus.volunteer.repository;

import com.greencampus.volunteer.model.Registration;
import com.greencampus.volunteer.model.RegistrationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    List<Registration> findByVolunteerId(Long volunteerId);
    boolean existsByVolunteerIdAndCampaignIdAndStatus(Long volunteerId, Long campaignId, RegistrationStatus status);
    long countByCampaignIdAndStatus(Long campaignId, RegistrationStatus status);
}
