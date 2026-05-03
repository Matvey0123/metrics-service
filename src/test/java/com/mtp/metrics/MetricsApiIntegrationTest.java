package com.mtp.metrics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MetricsApiIntegrationTest {

    private static final EmbeddedPostgres EMBEDDED_POSTGRES;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        try {
            EMBEDDED_POSTGRES = EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void registerDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> EMBEDDED_POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
    }

    @AfterAll
    static void stopPostgres() throws IOException {
        EMBEDDED_POSTGRES.close();
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void authIngestAndStats() throws Exception {
        var baseUrl = "http://localhost:" + port;
        var jsonHeaders = jsonHeaders();

        var authJson = OBJECT_MAPPER.writeValueAsString(Map.of("clientID", "integration-client"));
        ResponseEntity<String> authResponse = restTemplate.exchange(
                baseUrl + "/auth",
                HttpMethod.POST,
                new HttpEntity<>(authJson, jsonHeaders),
                String.class
        );
        assertThat(authResponse.getStatusCode().is2xxSuccessful()).isTrue();
        JsonNode authBody = OBJECT_MAPPER.readTree(authResponse.getBody());
        String jwt = authBody.get("jwt").asText();
        assertThat(jwt).isNotBlank();

        var metricJson = OBJECT_MAPPER.writeValueAsString(Map.of(
                "timestamp", "2024-06-15T10:00:00Z",
                "value", new BigDecimal("2.5"),
                "payload", Map.of("source", "integration-test")
        ));
        var authorized = new HttpHeaders();
        authorized.setContentType(MediaType.APPLICATION_JSON);
        authorized.setBearerAuth(jwt);
        ResponseEntity<Void> postMetric = restTemplate.exchange(
                baseUrl + "/metrics",
                HttpMethod.POST,
                new HttpEntity<>(metricJson, authorized),
                Void.class
        );
        assertThat(postMetric.getStatusCode().value()).isEqualTo(201);

        var statsUrl = baseUrl + "/metrics?from=2024-06-15T00:00:00Z&to=2024-06-15T23:59:59Z";
        ResponseEntity<String> statsResponse = restTemplate.exchange(
                statsUrl,
                HttpMethod.GET,
                new HttpEntity<>(authorized),
                String.class
        );
        assertThat(statsResponse.getStatusCode().is2xxSuccessful()).isTrue();
        JsonNode stats = OBJECT_MAPPER.readTree(statsResponse.getBody());
        assertThat(stats.get("count").asLong()).isEqualTo(1L);
        assertThat(stats.get("avg").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(stats.get("min").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(stats.get("max").decimalValue()).isEqualByComparingTo("2.5");
    }

    private static HttpHeaders jsonHeaders() {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
