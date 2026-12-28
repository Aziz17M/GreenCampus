package com.greencampus.volunteer.service;

import com.greencampus.volunteer.client.CampaignDto;
import com.greencampus.volunteer.client.CampaignGateway;
import com.greencampus.volunteer.exception.ApiException;
import com.greencampus.volunteer.model.Registration;
import com.greencampus.volunteer.model.RegistrationStatus;
import com.greencampus.volunteer.repository.RegistrationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class RegistrationService {
    private final RegistrationRepository registrations;
    private final VolunteerService volunteerService;
    private final CampaignGateway campaigns;

    public RegistrationService(RegistrationRepository registrations, VolunteerService volunteerService,
                               CampaignGateway campaigns) {
        this.registrations = registrations;
        this.volunteerService = volunteerService;
        this.campaigns = campaigns;
    }

    public Registration register(Long volunteerId, Long campaignId) {
        volunteerService.get(volunteerId);
        CampaignDto campaign = campaigns.getCampaign(campaignId);
        if (!campaign.isOpen()) {
            throw new ApiException(HttpStatus.CONFLICT, "La campagne n'est pas ouverte");
        }
        if (campaign.maxPlaces() == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Réponse incomplète du service campagnes");
        }
        return reserve(volunteerId, campaignId, campaign.maxPlaces());
    }

    // synchronized : empêche deux requêtes de prendre la dernière place (valable pour une seule instance)
    private synchronized Registration reserve(Long volunteerId, Long campaignId, int maxPlaces) {
        if (registrations.existsByVolunteerIdAndCampaignIdAndStatus(volunteerId, campaignId, RegistrationStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.CONFLICT, "Déjà inscrit à cette campagne");
        }
        if (registrations.countByCampaignIdAndStatus(campaignId, RegistrationStatus.ACTIVE) >= maxPlaces) {
            throw new ApiException(HttpStatus.CONFLICT, "Campagne complète");
        }
        return registrations.save(new Registration(volunteerId, campaignId));
    }

    public List<Registration> findByVolunteer(Long volunteerId) {
        volunteerService.get(volunteerId);
        return registrations.findByVolunteerId(volunteerId);
    }

    public void cancel(Long registrationId) {
        Registration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscription introuvable"));
        registration.cancel();
        registrations.save(registration);
    }
}
