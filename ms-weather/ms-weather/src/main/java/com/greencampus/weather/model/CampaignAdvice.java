package com.greencampus.weather.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

/** Dernier conseil donné pour une campagne. Sert de repli si ms-campaign est en panne. */
@Entity
public class CampaignAdvice {
    @Id
    private Long campaignId;
    private String title;
    private LocalDate campaignDate;
    private int favorableRate;
    @Enumerated(EnumType.STRING)
    private AdviceLevel level;
    @Enumerated(EnumType.STRING)
    private Risk mainRisk;
    private int basedOnDays;
    private Instant computedAt;

    protected CampaignAdvice() {}

    public CampaignAdvice(Long campaignId, String title, LocalDate campaignDate, int favorableRate,
                          AdviceLevel level, Risk mainRisk, int basedOnDays) {
        this.campaignId = campaignId;
        this.title = title;
        this.campaignDate = campaignDate;
        this.favorableRate = favorableRate;
        this.level = level;
        this.mainRisk = mainRisk;
        this.basedOnDays = basedOnDays;
        this.computedAt = Instant.now();
    }

    public Long getCampaignId() { return campaignId; }
    public String getTitle() { return title; }
    public LocalDate getCampaignDate() { return campaignDate; }
    public int getFavorableRate() { return favorableRate; }
    public AdviceLevel getLevel() { return level; }
    public Risk getMainRisk() { return mainRisk; }
    public int getBasedOnDays() { return basedOnDays; }
    public Instant getComputedAt() { return computedAt; }
}
