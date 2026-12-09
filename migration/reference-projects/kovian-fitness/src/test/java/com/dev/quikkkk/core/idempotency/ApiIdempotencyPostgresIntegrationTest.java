package com.dev.quikkkk.core.idempotency;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ApiIdempotencyPostgresIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("teamrk")
            .withUsername("teamrk")
            .withPassword("teamrk");

    private static NamedParameterJdbcTemplate jdbc;
    private static ApiIdempotencyService service;

    @BeforeAll
    static void startDatabase() {
        POSTGRES.start();

        var dataSource = new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(),
            POSTGRES.getUsername(),
            POSTGRES.getPassword());

        jdbc = new NamedParameterJdbcTemplate(dataSource);
        jdbc.getJdbcTemplate().execute("""
            CREATE TABLE api_idempotency_keys (
                id UUID PRIMARY KEY,
                idempotency_key VARCHAR(200) NOT NULL,
                actor_key VARCHAR(200) NOT NULL,
                http_method VARCHAR(12) NOT NULL,
                request_path VARCHAR(500) NOT NULL,
                status VARCHAR(20) NOT NULL
                    CHECK (status IN ('IN_PROGRESS','SUCCEEDED','FAILED')),
                response_status INTEGER,
                created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                expires_at TIMESTAMP NOT NULL,
                UNIQUE (idempotency_key, actor_key)
            )
            """);
        service = new ApiIdempotencyService(jdbc);
    }

    @AfterAll
    static void stopDatabase() {
        POSTGRES.stop();
    }

    @Test
    void postgresGuaranteesOnlyOneConcurrentClaim() throws Exception {
        var start = new CountDownLatch(2);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> claimAfter(start));
            var second = executor.submit(() -> claimAfter(start));

            var results = List.of(
                first.get(10, TimeUnit.SECONDS),
                second.get(10, TimeUnit.SECONDS));

            assertThat(results)
                .containsExactlyInAnyOrder(
                    ApiIdempotencyService.Claim.ACQUIRED,
                    ApiIdempotencyService.Claim.CONFLICT);

            assertThat(jdbc.getJdbcTemplate().queryForObject(
                "SELECT COUNT(*) FROM api_idempotency_keys",
                Integer.class)).isEqualTo(1);
        }
    }

    @Test
    void expiredKeyCanBeReclaimedWithoutCleanupJob() {
        var first = service.claim(
            "expired-key", "user:integration", "POST",
            "/api/v1/integration", Duration.ofHours(1));

        jdbc.getJdbcTemplate().update("""
            UPDATE api_idempotency_keys
            SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
            WHERE idempotency_key = 'expired-key'
              AND actor_key = 'user:integration'
            """);

        var reclaimed = service.claim(
            "expired-key", "user:integration", "POST",
            "/api/v1/integration", Duration.ofHours(1));

        assertThat(first).isEqualTo(ApiIdempotencyService.Claim.ACQUIRED);
        assertThat(reclaimed).isEqualTo(ApiIdempotencyService.Claim.ACQUIRED);
    }

    private static ApiIdempotencyService.Claim claimAfter(CountDownLatch start) {
        try {
            start.countDown();
            start.await(5, TimeUnit.SECONDS);
            return service.claim(
                "concurrent-key", "user:integration", "POST",
                "/api/v1/integration", Duration.ofHours(1));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
