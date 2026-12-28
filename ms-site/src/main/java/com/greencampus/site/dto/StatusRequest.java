package com.greencampus.site.dto;

import com.greencampus.site.model.SiteStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull SiteStatus status) {}
