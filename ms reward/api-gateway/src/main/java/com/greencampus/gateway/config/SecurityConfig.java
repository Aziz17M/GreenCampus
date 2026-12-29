package com.greencampus.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Securite centralisee de la plateforme (appliquee par l'API Gateway avant routage).
 *
 * <pre>
 * Public                         : POST /api/auth/login, POST /api/volunteers, /actuator/health**, /fallback/**
 * Authentifie (tout role)        : GET /api/campaigns/**, GET /api/sites/**, /api/weather/**,
 *                                  /api/volunteers/** (hors POST), /api/registrations/**,
 *                                  /api/rewards/**, /api/badges/**, GET /api/auth/me
 * ORGANISATEUR ou ADMINISTRATEUR : POST/PUT /api/campaigns/**
 * ADMINISTRATEUR                 : POST/PUT /api/sites/**
 * </pre>
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, ReactiveJwtDecoder jwtDecoder) {
        ReactiveJwtAuthenticationConverter jwtConverter = new ReactiveJwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles == null) {
                return Flux.empty();
            }
            List<GrantedAuthority> authorities = roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
            return Flux.fromIterable(authorities);
        });

        ServerAuthenticationEntryPoint unauthorized = (exchange, ex) ->
                writeProblem(exchange, HttpStatus.UNAUTHORIZED,
                        "Authentification requise : token JWT Bearer manquant ou invalide");
        ServerAccessDeniedHandler forbidden = (exchange, denied) ->
                writeProblem(exchange, HttpStatus.FORBIDDEN,
                        "Acces refuse : role insuffisant pour cette ressource");

        return http
                .cors(Customizer.withDefaults())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/api/auth/login", "/actuator/health", "/actuator/health/**",
                                "/actuator/info", "/fallback/**").permitAll()
                        // Inscription d'un nouveau benevole : ouverte
                        .pathMatchers(HttpMethod.POST, "/api/volunteers").permitAll()
                        // Creation / modification de campagne : organisateur ou administrateur
                        .pathMatchers(HttpMethod.POST, "/api/campaigns/**")
                        .hasAnyRole("ORGANISATEUR", "ADMINISTRATEUR")
                        .pathMatchers(HttpMethod.PUT, "/api/campaigns/**")
                        .hasAnyRole("ORGANISATEUR", "ADMINISTRATEUR")
                        // Gestion des sites : administrateur uniquement
                        .pathMatchers(HttpMethod.POST, "/api/sites/**").hasRole("ADMINISTRATEUR")
                        .pathMatchers(HttpMethod.PUT, "/api/sites/**").hasRole("ADMINISTRATEUR")
                        // Tout le reste necessite un token JWT valide
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt
                        .jwtDecoder(jwtDecoder)
                        .jwtAuthenticationConverter(jwtConverter)))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .build();
    }

    /**
     * Source CORS utilisee par Spring Security (login, reponses 401/403, routes).
     * Le CORS global de la Gateway ne s'applique qu'aux requetes routees ; ce bean
     * couvre aussi /api/auth/login et les erreurs de securite.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static Mono<Void> writeProblem(ServerWebExchange exchange, HttpStatus status, String detail) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        String instance = exchange.getRequest().getPath().value();
        String body = "{\"type\":\"about:blank\",\"title\":\"" + status.getReasonPhrase()
                + "\",\"status\":" + status.value()
                + ",\"detail\":\"" + detail
                + "\",\"instance\":\"" + instance + "\"}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
