package com.greencampus.weather.dto;

/** Une ligne par inscription active : soit un conseil, soit la raison de son absence. */
public record VolunteerAdviceItem(Long campaignId, CampaignAdviceResponse advice, String error) {}
