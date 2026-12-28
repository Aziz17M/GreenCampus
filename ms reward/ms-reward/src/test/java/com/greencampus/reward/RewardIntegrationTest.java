package com.greencampus.reward;

import com.greencampus.reward.repository.BadgeRepository;
import com.greencampus.reward.repository.PointsHistoryRepository;
import com.greencampus.reward.repository.ProcessedEventRepository;
import com.greencampus.reward.repository.RewardAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * Test d'integration complet :
 *   Kafka (broker embarque) -> TreePlantedListener -> RewardService -> H2
 * puis verification des API REST exposees.
 */
@ActiveProfiles("test")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "spring.kafka.listener.auto-startup=true"
        })
@EmbeddedKafka(partitions = 1, topics = {"tree-planted"})
class RewardIntegrationTest {

    private static final String TOPIC = "tree-planted";

    @LocalServerPort
    private int port;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RewardAccountRepository accountRepository;

    @Autowired
    private BadgeRepository badgeRepository;

    @Autowired
    private PointsHistoryRepository pointsHistoryRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanDatabase() {
        processedEventRepository.deleteAll();
        pointsHistoryRepository.deleteAll();
        badgeRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void plantationsMettentAJourPointsBadgesEtClassement() throws Exception {
        // 1er evenement : 4 arbres => 40 points, aucun badge
        sendEvent("{\"volunteerId\":101,\"campaignId\":7,\"treesPlanted\":4}");
        JsonNode reward = awaitReward(101, r -> r.get("totalTrees").asLong() == 4);
        assertThat(reward.get("totalPoints").asLong()).isEqualTo(40);
        assertThat(reward.get("badges").size()).isZero();
        assertThat(get("/badges/101").body()).isEqualTo("[]");

        // 2e evenement : +16 arbres => 20 arbres, 200 points, badge Forest Starter (seuil 20)
        sendEvent("{\"volunteerId\":101,\"campaignId\":7,\"treesPlanted\":16}");
        reward = awaitReward(101, r -> r.get("totalTrees").asLong() == 20);
        assertThat(reward.get("totalPoints").asLong()).isEqualTo(200);
        assertThat(reward.get("badges")).hasSize(1);
        JsonNode starter = reward.get("badges").get(0);
        assertThat(starter.get("code").asString()).isEqualTo("FOREST_STARTER");
        assertThat(starter.get("name").asString()).isEqualTo("Forest Starter");
        assertThat(starter.get("threshold").asInt()).isEqualTo(20);
        assertThat(get("/badges/101").statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(get("/badges/101").body())).hasSize(1);

        // 3e evenement : +80 arbres => 100 arbres, 1000 points, badge Green Guardian (seuil 100)
        sendEvent("{\"volunteerId\":101,\"campaignId\":8,\"treesPlanted\":80}");
        reward = awaitReward(101, r -> r.get("totalTrees").asLong() == 100);
        assertThat(reward.get("totalPoints").asLong()).isEqualTo(1000);
        assertThat(reward.get("badges")).hasSize(2);

        // Autres benevoles pour le classement
        sendEvent("{\"volunteerId\":202,\"campaignId\":7,\"treesPlanted\":30}"); // 300 pts, 30 arbres
        awaitReward(202, r -> r.get("totalPoints").asLong() == 300);
        sendEvent("{\"volunteerId\":303,\"campaignId\":7,\"treesPlanted\":10}"); // 100 pts, 10 arbres
        awaitReward(303, r -> r.get("totalPoints").asLong() == 100);

        HttpResponse<String> leaderboard = get("/rewards/leaderboard?limit=2");
        assertThat(leaderboard.statusCode()).isEqualTo(200);
        JsonNode board = objectMapper.readTree(leaderboard.body());
        assertThat(board).hasSize(2);
        assertThat(board.get(0).get("rank").asInt()).isEqualTo(1);
        assertThat(board.get(0).get("volunteerId").asLong()).isEqualTo(101);
        assertThat(board.get(0).get("totalPoints").asLong()).isEqualTo(1000);
        assertThat(board.get(0).get("totalTrees").asLong()).isEqualTo(100);
        assertThat(board.get(1).get("rank").asInt()).isEqualTo(2);
        assertThat(board.get(1).get("volunteerId").asLong()).isEqualTo(202);
        assertThat(board.get(1).get("totalPoints").asLong()).isEqualTo(300);

        HttpResponse<String> fullLeaderboard = get("/rewards/leaderboard");
        assertThat(objectMapper.readTree(fullLeaderboard.body())).hasSize(3);
        assertThat(objectMapper.readTree(fullLeaderboard.body()).get(2).get("volunteerId").asLong()).isEqualTo(303);
    }

    @Test
    void evenementAvecEventIdEstTraiteUneSeuleFois() throws Exception {
        String payload = "{\"volunteerId\":404,\"campaignId\":9,\"treesPlanted\":5,\"eventId\":\"evt-404-1\"}";
        sendEvent(payload);
        awaitReward(404, r -> r.get("totalPoints").asLong() == 50);

        // Meme evenement renvoye (doublon) : ne doit pas etre recompte
        sendEvent(payload);
        // Un autre evenement valide sert de barriere pour attendre que le doublon ait ete consomme
        sendEvent("{\"volunteerId\":404,\"campaignId\":9,\"treesPlanted\":1}");
        awaitReward(404, r -> r.get("totalTrees").asLong() >= 6);
        Thread.sleep(500);

        JsonNode reward = objectMapper.readTree(get("/rewards/404").body());
        assertThat(reward.get("totalTrees").asLong()).isEqualTo(6);
        assertThat(reward.get("totalPoints").asLong()).isEqualTo(60);
    }

    @Test
    void messagesInvalidesIgnoresEtParametresHorsBornesRejetes() throws Exception {
        // Aucun compte pour ce benevole : etat a zero
        HttpResponse<String> unknown = get("/rewards/999999");
        assertThat(unknown.statusCode()).isEqualTo(200);
        JsonNode zero = objectMapper.readTree(unknown.body());
        assertThat(zero.get("totalPoints").asLong()).isZero();
        assertThat(zero.get("totalTrees").asLong()).isZero();
        assertThat(zero.get("badges").size()).isZero();
        assertThat(get("/badges/999999").body()).isEqualTo("[]");

        // Parametres hors bornes => 400
        assertThat(get("/rewards/0").statusCode()).isEqualTo(400);
        assertThat(get("/badges/-1").statusCode()).isEqualTo(400);
        assertThat(get("/rewards/leaderboard?limit=0").statusCode()).isEqualTo(400);
        assertThat(get("/rewards/leaderboard?limit=101").statusCode()).isEqualTo(400);
        assertThat(get("/rewards/leaderboard?limit=abc").statusCode()).isEqualTo(400);

        // Messages Kafka invalides (JSON casse, champs manquants) : ignores sans bloquer la consommation
        sendEvent("ceci n'est pas du json");
        sendEvent("{\"volunteerId\":505,\"campaignId\":1,\"treesPlanted\":0}");
        sendEvent("{\"volunteerId\":505,\"campaignId\":1}");
        sendEvent("{\"volunteerId\":505,\"campaignId\":1,\"treesPlanted\":2}");

        // Documentation OpenAPI / Swagger UI
        HttpResponse<String> apiDocs = get("/v3/api-docs");
        assertThat(apiDocs.statusCode()).isEqualTo(200);
        assertThat(apiDocs.body()).contains("/rewards/{volunteerId}").contains("/badges/{volunteerId}").contains("/rewards/leaderboard");
        assertThat(get("/swagger-ui/index.html").statusCode()).isEqualTo(200);

        JsonNode reward = awaitReward(505, r -> r.get("totalTrees").asLong() == 2);
        Thread.sleep(300);
        reward = objectMapper.readTree(get("/rewards/505").body());
        assertThat(reward.get("totalPoints").asLong()).isEqualTo(20);
        assertThat(reward.get("totalTrees").asLong()).isEqualTo(2);
    }

    private void sendEvent(String payload) throws Exception {
        kafkaTemplate.send(TOPIC, payload).get(10, TimeUnit.SECONDS);
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json")
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode awaitReward(long volunteerId, Predicate<JsonNode> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        JsonNode last = null;
        while (System.nanoTime() < deadline) {
            HttpResponse<String> response = get("/rewards/" + volunteerId);
            if (response.statusCode() == 200) {
                last = objectMapper.readTree(response.body());
                if (condition.test(last)) {
                    return last;
                }
            }
            Thread.sleep(150);
        }
        fail("Condition non atteinte pour le benevole " + volunteerId + " ; dernier etat = " + last);
        return last;
    }
}
