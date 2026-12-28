package com.greencampus.gateway.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Parametres de securite de la Gateway (JWT + comptes de demonstration).
 * Surchargeables par le Config Server ou par variables d'environnement.
 */
@Validated
@ConfigurationProperties(prefix = "greencampus.gateway")
public class GatewaySecurityProperties {

    private final Jwt jwt = new Jwt();

    private List<@Valid User> users = new ArrayList<>();

    public Jwt getJwt() {
        return jwt;
    }

    public List<User> getUsers() {
        return users;
    }

    public void setUsers(List<User> users) {
        this.users = users;
    }

    public static class Jwt {

        /** Cle secrete HMAC-SHA256 : 32 caracteres minimum. */
        @NotBlank
        @Size(min = 32, message = "doit contenir au moins 32 caracteres pour HS256")
        private String secret = "greencampus-dev-secret-key-change-me-0123456789";

        @NotBlank
        private String issuer = "greencampus-gateway";

        @NotNull
        private Duration ttl = Duration.ofHours(1);

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public Duration getTtl() {
            return ttl;
        }

        public void setTtl(Duration ttl) {
            this.ttl = ttl;
        }
    }

    public static class User {

        @NotBlank
        private String username;

        @NotBlank
        private String password;

        private List<String> roles = new ArrayList<>();

        /** Identifiant metier du benevole associe au compte (optionnel). */
        private Long volunteerId;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }

        public Long getVolunteerId() {
            return volunteerId;
        }

        public void setVolunteerId(Long volunteerId) {
            this.volunteerId = volunteerId;
        }
    }
}
