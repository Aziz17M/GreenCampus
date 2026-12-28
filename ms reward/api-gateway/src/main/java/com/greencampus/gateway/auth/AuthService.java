package com.greencampus.gateway.auth;

import com.greencampus.gateway.config.GatewaySecurityProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

/**
 * Authentification simplifiee (comptes de demonstration) et emission des tokens JWT signes HS256.
 */
@Service
public class AuthService {

    private final JwtEncoder jwtEncoder;
    private final GatewaySecurityProperties properties;

    public AuthService(JwtEncoder jwtEncoder, GatewaySecurityProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public LoginResponse login(LoginRequest request) {
        GatewaySecurityProperties.User user = properties.getUsers().stream()
                .filter(candidate -> candidate.getUsername().equals(request.username()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides"));

        boolean passwordMatches = MessageDigest.isEqual(
                user.getPassword().getBytes(StandardCharsets.UTF_8),
                request.password().getBytes(StandardCharsets.UTF_8));
        if (!passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }

        String token = issueToken(user);
        return new LoginResponse(token, "Bearer", properties.getJwt().getTtl().toSeconds(),
                user.getUsername(), List.copyOf(user.getRoles()), user.getVolunteerId());
    }

    private String issueToken(GatewaySecurityProperties.User user) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(properties.getJwt().getIssuer())
                .issuedAt(now)
                .expiresAt(now.plus(properties.getJwt().getTtl()))
                .subject(user.getUsername())
                .claim("roles", List.copyOf(user.getRoles()));
        if (user.getVolunteerId() != null) {
            claims.claim("volunteerId", user.getVolunteerId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
