package com.greencampus.site.dto;

import jakarta.validation.constraints.*;

public record SiteRequest(
        @NotBlank String name,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @NotNull @Positive Double areaSqm,
        @Positive int capacity,
        @NotBlank String soilType) {}
