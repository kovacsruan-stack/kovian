package com.dev.quikkkk.modules.ai.service;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

class AIProgramPublicationConcurrencyPostgresIT {

    @Test
    void oneConcurrentTransactionPublishesAndSecondSeesPublishedReview() throws Exception {
        try (var postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();
            try (Connection setup = connection(postgres)) {
                setup.createStatement().execute("""
                    CREATE TABLE ai_recommendation_reviews (
                        id VARCHAR(36) PRIMARY KEY,
                        status VARCHAR(40) NOT NULL,
                        recommendation_type VARCHAR(80) NOT NULL,
                        content TEXT NOT NULL,
                        publication_id VARCHAR(36),
                        published_by VARCHAR(36),
                        published_date TIMESTAMP
                    )
                    """);
                setup.createStatement().execute(
                        "INSERT INTO ai_recommendation_reviews(id,status,recommendation_type,content) " +
                        "VALUES('review-publication','APPROVED','AI_WORKOUT_PROGRAM','{}')");
            }

            ExecutorService pool = Executors.newFixedThreadPool(2);
            CyclicBarrier barrier = new CyclicBarrier(2);
            try {
                Callable<Boolean> publish = () -> {
                    try (Connection c = connection(postgres)) {
                        c.setAutoCommit(false);
                        barrier.await(10, TimeUnit.SECONDS);

                        String publicationId;
                        try (PreparedStatement lock = c.prepareStatement(
                                "SELECT id,status,publication_id FROM ai_recommendation_reviews WHERE id='review-publication' FOR UPDATE");
                             var rs = lock.executeQuery()) {
                            rs.next();
                            if (!"APPROVED".equals(rs.getString("status")) || rs.getString("publication_id") != null) {
                                c.rollback();
                                return false;
                            }
                            publicationId = java.util.UUID.randomUUID().toString();
                        }

                        try (PreparedStatement update = c.prepareStatement(
                                "UPDATE ai_recommendation_reviews SET publication_id=?,published_by='trainer-1',published_date=CURRENT_TIMESTAMP " +
                                "WHERE id='review-publication' AND status='APPROVED' AND publication_id IS NULL")) {
                            int updated = 0;
                            update.setString(1, publicationId);
                            updated = update.executeUpdate();
                            if (updated != 1) {
                                c.rollback();
                                return false;
                            }
                        }
                        c.commit();
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                };

                List<Future<Boolean>> futures = pool.invokeAll(List.of(publish, publish));
                long successes = futures.stream().map(this::get).filter(Boolean::booleanValue).count();
                assertThat(successes).isEqualTo(1);
            } finally {
                pool.shutdownNow();
                assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
            }

            try (Connection c = connection(postgres)) {
                try (var rs = c.createStatement().executeQuery(
                        "SELECT COUNT(*) FROM ai_recommendation_reviews WHERE publication_id IS NOT NULL")) {
                    rs.next();
                    assertThat(rs.getInt(1)).isEqualTo(1);
                }
            }
        }
    }

    private Connection connection(PostgreSQLContainer<?> postgres) throws Exception {
        return postgres.createConnection("");
    }

    private Boolean get(Future<Boolean> future) {
        try { return future.get(20, TimeUnit.SECONDS); }
        catch (Exception e) { throw new AssertionError(e); }
    }
}
