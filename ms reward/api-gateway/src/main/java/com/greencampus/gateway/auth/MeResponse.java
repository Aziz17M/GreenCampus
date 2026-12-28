package com.greencampus.gateway.auth;

import java.time.Instant;
import java.util.List;

public record MeResponse(
        String username,
        List<String> roles,
        Long volunteerId,
        Instant issuedAt,
        Instant expiresAt) {
}
