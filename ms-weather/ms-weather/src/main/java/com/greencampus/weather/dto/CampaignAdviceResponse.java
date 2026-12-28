package com.greencampus.weather.dto;

import com.greencampus.weather.model.AdviceLevel;
import com.greencampus.weather.model.CampaignAdvice;
import com.greencampus.weather.model.Risk;
import java.time.Instant;
import java.time.LocalDate;

/** fromHistory = true : ms-campaign est en panne, c'est le dernier conseil enregistré. */
public record CampaignAdviceResponse(Long campaignId, String title, LocalDate date, int favorableRate,
                                     AdviceLevel level, Risk mainRisk, int basedOnDays,
                                     Instant computedAt, boolean fromHistory) {

    public static CampaignAdviceResponse of(CampaignAdvice a, boolean fromHistory) {
        return new CampaignAdviceResponse(a.getCampaignId(), a.getTitle(), a.getCampaignDate(), a.getFavorableRate(),
                a.getLevel(), a.getMainRisk(), a.getBasedOnDays(), a.getComputedAt(), fromHistory);
    }
}
