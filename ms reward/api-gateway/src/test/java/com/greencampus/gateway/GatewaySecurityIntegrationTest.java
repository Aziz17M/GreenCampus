package com.greencampus.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests d'integration de la Gateway :
 * - emission / validation des tokens JWT
 * - matrice de roles (401 sans token, 403 si role insuffisant)
 * - repli 503 (CircuitBreaker) quand le microservice cible n'est pas disponible
 *   (dans ce test, aucun microservice n'est enregistre dans Eureka).
 */
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void loginJwtEtValidationDesAcces() throws Exception {
        HttpResponse<String> login = login("benevole", "benevole123");
        assertThat(login.statusCode()).isEqualTo(200);
        JsonNode loginBody = objectMapper.readTree(login.body());
        String token = loginBody.get("accessToken").asString();
        assertThat(token).isNotBlank();
        assertThat(loginBody.get("tokenType").asString()).isEqualTo("Bearer");
        assertThat(loginBody.get("username").asString()).isEqualTo("benevole");
        assertThat(loginBody.get("volunteerId").asLong()).isEqualTo(1);
        assertThat(loginBody.get("roles").toString()).contains("BENEVOLE");

        // /api/auth/me : lit les claims du token
        HttpResponse<String> me = get("/api/auth/me", token);
        assertThat(me.statusCode()).isEqualTo(200);
        JsonNode meBody = objectMapper.readTree(me.body());
        assertThat(meBody.get("username").asString()).isEqualTo("benevole");
        assertThat(meBody.get("roles").toString()).contains("BENEVOLE");

        // Mauvais identifiants
        assertThat(login("benevole", "mauvais").statusCode()).isEqualTo(401);
        assertThat(login("inconnu", "x").statusCode()).isEqualTo(401);

        // Sans token : 401 ProblemDetail
        HttpResponse<String> withoutToken = get("/api/rewards/1", null);
        assertThat(withoutToken.statusCode()).isEqualTo(401);
        assertThat(withoutToken.body()).contains("Authentification requise");

        // Token invalide : 401
        assertThat(get("/api/rewards/1", "token.invalide.xyz").statusCode()).isEqualTo(401);

        // Token valide mais ms-reward absent : le CircuitBreaker renvoie le repli 503
        HttpResponse<String> routed = get("/api/rewards/1", token);
        assertThat(routed.statusCode()).isEqualTo(503);
        assertThat(routed.body()).contains("indisponible");
        assertThat(routed.body()).contains("ms-reward");
    }

    @Test
    void matriceDesRoles() throws Exception {
        String benevole = accessToken("benevole", "benevole123");
        String organisateur = accessToken("organisateur", "organisateur123");
        String admin = accessToken("admin", "admin123");

        // Creation de campagne : interdite au benevole, autorisee a l'organisateur
        assertThat(post("/api/campaigns", "{}", benevole).statusCode()).isEqualTo(403);
        HttpResponse<String> organiserCampaign = post("/api/campaigns", "{}", organisateur);
        assertThat(organiserCampaign.statusCode()).isEqualTo(503);
        assertThat(organiserCampaign.body()).contains("ms-campaign");

        // Gestion des sites : interdite a l'organisateur, autorisee a l'administrateur
        assertThat(post("/api/sites", "{}", organisateur).statusCode()).isEqualTo(403);
        HttpResponse<String> adminSite = post("/api/sites", "{}", admin);
        assertThat(adminSite.statusCode()).isEqualTo(503);
        assertThat(adminSite.body()).contains("ms-site");

        // Inscription d'un benevole : accessible sans token (la requete atteint le routage)
        HttpResponse<String> register = post("/api/volunteers", "{}", null);
        assertThat(register.statusCode()).isEqualTo(503);
        assertThat(register.body()).contains("ms-volunteer");

        // Badges : accessibles avec un token valide (routage vers ms-reward)
        HttpResponse<String> badges = get("/api/badges/1", benevole);
        assertThat(badges.statusCode()).isEqualTo(503);
        assertThat(badges.body()).contains("ms-reward");
    }

    private HttpResponse<String> login(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        return post("/api/auth/login", body, null);
    }

    private String accessToken(String username, String password) throws Exception {
        HttpResponse<String> response = login(username, password);
        assertThat(response.statusCode()).isEqualTo(200);
        return objectMapper.readTree(response.body()).get("accessToken").asString();
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
