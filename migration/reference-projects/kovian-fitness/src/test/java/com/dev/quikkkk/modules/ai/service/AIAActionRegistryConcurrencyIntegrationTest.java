package com.dev.quikkkk.modules.ai.service;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

class AIAActionRegistryConcurrencyIntegrationTest {

    @Test
    void postgresAllowsOnlyOneAtomicActionClaim() throws Exception {
        try (var postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();

            JdbcTemplate jdbc = jdbc(postgres);
            jdbc.execute("""
                CREATE TABLE ai_action_registry (
                    id VARCHAR(36) PRIMARY KEY,
                    client_id VARCHAR(36) NOT NULL,
                    status VARCHAR(30) NOT NULL,
                    executing_date TIMESTAMP
                )
                """);
            jdbc.update(
                "INSERT INTO ai_action_registry(id,client_id,status) VALUES('action-1','client-1','PREVIEW')"
            );

            ExecutorService pool = Executors.newFixedThreadPool(2);
            CountDownLatch ready = new CountDownLatch(2);
            CyclicBarrier start = new CyclicBarrier(2);

            Callable<Integer> claim = () -> {
                ready.countDown();
                ready.await(5, TimeUnit.SECONDS);
                start.await(5, TimeUnit.SECONDS);
                try (Connection connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
                     PreparedStatement statement = connection.prepareStatement("""
                         UPDATE ai_action_registry
                         SET status='EXECUTING', executing_date=CURRENT_TIMESTAMP
                         WHERE id='action-1' AND client_id='client-1' AND status='PREVIEW'
                         """)) {
                    return statement.executeUpdate();
                }
            };

            List<Future<Integer>> futures = pool.invokeAll(List.of(claim, claim));
            pool.shutdown();
            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

            long winners = futures.stream()
                .mapToInt(this::get)
                .filter(value -> value == 1)
                .count();

            assertThat(winners).isEqualTo(1);
            assertThat(jdbc.queryForObject(
                "SELECT status FROM ai_action_registry WHERE id='action-1'",
                String.class
            )).isEqualTo("EXECUTING");
        }
    }

    @Test
    void staleExecutingActionIsRecoveredAndAudited() {
        try (var postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();

            JdbcTemplate jdbc = jdbc(postgres);
            jdbc.execute("""
                CREATE TABLE ai_action_registry (
                    id VARCHAR(36) PRIMARY KEY,
                    client_id VARCHAR(36) NOT NULL,
                    action_type VARCHAR(80) NOT NULL,
                    action_payload TEXT NOT NULL,
                    status VARCHAR(30) NOT NULL,
                    executing_date TIMESTAMP,
                    error_message TEXT,
                    failed_date TIMESTAMP,
                    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);
            jdbc.execute("""
                CREATE TABLE ai_action_audit_snapshots (
                    id VARCHAR(36) PRIMARY KEY,
                    action_id VARCHAR(36) NOT NULL,
                    client_id VARCHAR(36) NOT NULL,
                    phase VARCHAR(20) NOT NULL,
                    entity_type VARCHAR(80) NOT NULL,
                    entity_id VARCHAR(36) NOT NULL,
                    before_state TEXT,
                    after_state TEXT,
                    changed_fields TEXT,
                    created_by VARCHAR(36) NOT NULL,
                    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);

            jdbc.update("""
                INSERT INTO ai_action_registry(
                    id,client_id,action_type,action_payload,status,executing_date
                )
                VALUES(
                    'action-stale','client-1','APPLY_WORKOUT_EXERCISE_SUBSTITUTION',
                    '{"workoutPlanExerciseId":"exercise-1"}','EXECUTING',?
                )
                """, LocalDateTime.now().minusMinutes(30));

            var service = new AIAActionFailureService(
                new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(jdbc),
                new ObjectMapper()
            );

            int recovered = service.recoverStaleExecutingActions(15);

            assertThat(recovered).isEqualTo(1);
            Map<String,Object> action = jdbc.queryForMap(
                "SELECT status,error_message FROM ai_action_registry WHERE id='action-stale'"
            );
            assertThat(action.get("status")).isEqualTo("FAILED");
            assertThat(action.get("error_message")).isNotNull();

            Map<String,Object> audit = jdbc.queryForMap(
                "SELECT phase,created_by FROM ai_action_audit_snapshots WHERE action_id='action-stale'"
            );
            assertThat(audit.get("phase")).isEqualTo("RECOVERY");
            assertThat(audit.get("created_by")).isEqualTo("SYSTEM");
        }
    }

    private JdbcTemplate jdbc(PostgreSQLContainer<?> postgres) {
        var dataSource = new DriverManagerDataSource(
            postgres.getJdbcUrl(),
            postgres.getUsername(),
            postgres.getPassword()
        );
        return new JdbcTemplate(dataSource);
    }

    private int get(Future<Integer> future) {
        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
