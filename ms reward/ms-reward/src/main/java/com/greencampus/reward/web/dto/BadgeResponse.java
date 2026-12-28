package com.greencampus.reward.web.dto;

import com.greencampus.reward.domain.Badge;

import java.time.Instant;

public record BadgeResponse(String code, String name, int threshold, Instant awardedAt) {

    public static BadgeResponse from(Badge badge) {
        return new BadgeResponse(badge.getCode(), badge.getName(), badge.getThreshold(), badge.getAwardedAt());
    }
}
