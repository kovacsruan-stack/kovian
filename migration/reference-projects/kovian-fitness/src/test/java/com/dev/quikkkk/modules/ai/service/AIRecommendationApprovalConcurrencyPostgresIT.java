package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

class AIRecommendationApprovalConcurrencyPostgresIT {
    @Test
    void concurrentReviewCannotApproveSamePendingRecommendationTwice() throws Exception {
        try (var postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();
            var jdbc = new NamedParameterJdbcTemplate(new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
            jdbc.getJdbcTemplate().execute("""
                CREATE TABLE ai_recommendation_reviews (
                    id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL, recommendation_type VARCHAR(80) NOT NULL,
                    title VARCHAR(255) NOT NULL, content TEXT NOT NULL, evidence_context TEXT, source_generation_id VARCHAR(36),
                    status VARCHAR(40) NOT NULL, reviewer_user_id VARCHAR(36), reviewer_note TEXT, reviewed_date TIMESTAMP,
                    publication_id VARCHAR(36), published_by VARCHAR(36), published_date TIMESTAMP, created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);
            jdbc.update("INSERT INTO ai_recommendation_reviews (id,client_id,recommendation_type,title,content,status) VALUES ('review-1','client-1','AI_WORKOUT_PROGRAM','Programa','{}','PENDING')", Map.of());
            var service = new AIRecommendationApprovalService(jdbc, null);
            var pool = Executors.newFixedThreadPool(2);
            var barrier = new CyclicBarrier(2);
            try {
                Callable<Boolean> approve = () -> {
                    UserPrincipal principal = new UserPrincipal("admin-1", "admin@test", Set.of("ADMIN"));
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
                    try {
                        barrier.await(10, TimeUnit.SECONDS);
                        service.review(principal, "review-1", "APPROVED", null);
                        return true;
                    } catch (Exception ex) { return false; }
                    finally { SecurityContextHolder.clearContext(); }
                };
                List<Future<Boolean>> futures = pool.invokeAll(List.of(approve, approve));
                long successes = futures.stream().map(this::get).filter(Boolean::booleanValue).count();
                assertThat(successes).isEqualTo(1);
                assertThat(jdbc.getJdbcTemplate().queryForObject("SELECT COUNT(*) FROM ai_recommendation_reviews WHERE status='APPROVED'", Integer.class)).isEqualTo(1);
            } finally {
                pool.shutdownNow();
                assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
            }
        }
    }
    private Boolean get(Future<Boolean> future) {
        try { return future.get(20, TimeUnit.SECONDS); } catch (Exception e) { throw new AssertionError(e); }
    }
}