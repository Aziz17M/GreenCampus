package com.greencampus.volunteer.dto;

import jakarta.validation.constraints.NotNull;

public record RegistrationRequest(@NotNull Long campaignId) {}
