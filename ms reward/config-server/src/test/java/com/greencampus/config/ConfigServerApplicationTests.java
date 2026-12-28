package com.greencampus.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTests {

	@Value("${local.server.port}")
	private int port;

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

	@Test
	void sertLaConfigurationDeMsRewardEtDeLaGateway() throws Exception {
		HttpResponse<String> reward = get("/ms-reward/default");
		assertThat(reward.statusCode()).isEqualTo(200);
		assertThat(reward.body()).contains("points-per-tree").contains("tree-planted-topic").contains("FOREST_STARTER");

		HttpResponse<String> gateway = get("/api-gateway/default");
		assertThat(gateway.statusCode()).isEqualTo(200);
		assertThat(gateway.body()).contains("greencampus.gateway.jwt.secret").contains("greencampus.gateway.jwt.ttl");

		HttpResponse<String> unknownProfile = get("/ms-reward/test");
		assertThat(unknownProfile.statusCode()).isEqualTo(200);
		assertThat(unknownProfile.body()).contains("points-per-tree");

		HttpResponse<String> health = get("/actuator/health");
		assertThat(health.statusCode()).isEqualTo(200);
		assertThat(health.body()).contains("\"status\":\"UP\"");
	}

	private HttpResponse<String> get(String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}
}
