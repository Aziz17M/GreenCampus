package com.greencampus.weather.service;

import com.greencampus.weather.client.*;
import com.greencampus.weather.dto.*;
import com.greencampus.weather.exception.ApiException;
import com.greencampus.weather.model.CampaignAdvice;
import com.greencampus.weather.repository.CampaignAdviceRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AdviceService {
    private final PartnerGateway partners;
    private final WeatherService weather;
    private final CampaignAdviceRepository advices;

    public AdviceService(PartnerGateway partners, WeatherService weather, CampaignAdviceRepository advices) {
        this.partners = partners;
        this.weather = weather;
        this.advices = advices;
    }

    public CampaignAdviceResponse adviseCampaign(Long campaignId) {
        CampaignDto campaign;
        try {
            campaign = partners.getCampaign(campaignId);
        } catch (ApiException e) {
            if (e.getStatus() != HttpStatus.SERVICE_UNAVAILABLE) throw e;
            // Repli : dernier conseil connu, sinon 503
            return advices.findById(campaignId).map(a -> CampaignAdviceResponse.of(a, true)).orElseThrow(() -> e);
        }
        if (campaign.date() == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Réponse incomplète du service campagnes");
        }
        SeasonalAdvice s = weather.adviseDate(campaign.date());
        CampaignAdvice saved = advices.save(new CampaignAdvice(campaignId, campaign.title(), s.date(),
                s.favorableRate(), s.level(), s.mainRisk(), s.basedOnDays()));
        return CampaignAdviceResponse.of(saved, false);
    }

    /** Une campagne en erreur n'empêche pas de renvoyer les autres conseils. */
    public List<VolunteerAdviceItem> adviseVolunteer(Long volunteerId) {
        return partners.getRegistrations(volunteerId).stream()
                .filter(RegistrationDto::isActive)
                .map(r -> adviceItem(r.campaignId()))
                .toList();
    }

    private VolunteerAdviceItem adviceItem(Long campaignId) {
        try {
            return new VolunteerAdviceItem(campaignId, adviseCampaign(campaignId), null);
        } catch (ApiException e) {
            return new VolunteerAdviceItem(campaignId, null, e.getMessage());
        }
    }
}
