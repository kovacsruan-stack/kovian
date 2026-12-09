package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalEventRecoveryPostgresIT extends AbstractIntegrationTest {

    @Test
    void recoverySchemaSupportsBoundedWebhookRetryState() throws Exception {
        migrate();
        try (Connection connection = connection()) {
            assertThat(hasColumn(connection, "payment_gateway_webhook_events", "attempts")).isTrue();
            assertThat(hasColumn(connection, "payment_gateway_webhook_events", "next_attempt_at")).isTrue();
            assertThat(hasColumn(connection, "payment_gateway_webhook_events", "processing_at")).isTrue();
            assertThat(hasColumn(connection, "commercial_checkout_events", "attempts")).isTrue();
            assertThat(hasColumn(connection, "commercial_checkout_events", "next_attempt_at")).isTrue();
            assertThat(hasColumn(connection, "commercial_checkout_events", "processing_at")).isTrue();

            connection.createStatement().execute("""
                INSERT INTO payment_gateway_webhook_events
                    (id,provider,event_id,resource_id,signature_valid,payload,attempts,next_attempt_at)
                VALUES
                    ('recovery-event-1','MERCADO_PAGO','recovery-1','resource-1',true,'{}'::jsonb,7,CURRENT_TIMESTAMP)
                """);

            int claimed = connection.createStatement().executeUpdate("""
                UPDATE payment_gateway_webhook_events
                SET processing_at=CURRENT_TIMESTAMP,processing_by='test-worker',attempts=attempts+1
                WHERE id IN (
                    SELECT id FROM payment_gateway_webhook_events
                    WHERE processed=false AND signature_valid=true
                      AND next_attempt_at<=CURRENT_TIMESTAMP
                      AND (processing_at IS NULL OR processing_at<CURRENT_TIMESTAMP-INTERVAL '10 minutes')
                    FOR UPDATE SKIP LOCKED
                )
                """);

            assertThat(claimed).isEqualTo(1);
            assertThat(scalar(connection, "SELECT attempts FROM payment_gateway_webhook_events WHERE id='recovery-event-1'")).isEqualTo(8);
            assertThat(scalar(connection, "SELECT processing_by FROM payment_gateway_webhook_events WHERE id='recovery-event-1'")).isEqualTo("test-worker");
        }
    }

    @Test
    void invalidSignatureEventsAreNotEligibleForRecovery() throws Exception {
        migrate();
        try (Connection connection = connection()) {
            connection.createStatement().execute("""
                INSERT INTO payment_gateway_webhook_events
                    (id,provider,event_id,resource_id,signature_valid,payload)
                VALUES
                    ('recovery-invalid-1','MERCADO_PAGO','invalid-1','resource-invalid',false,'{}'::jsonb)
                """);

            int claimed = connection.createStatement().executeUpdate("""
                UPDATE payment_gateway_webhook_events
                SET processing_at=CURRENT_TIMESTAMP,processing_by='test-worker',attempts=attempts+1
                WHERE id IN (
                    SELECT id FROM payment_gateway_webhook_events
                    WHERE processed=false AND signature_valid=true
                      AND next_attempt_at<=CURRENT_TIMESTAMP
                    FOR UPDATE SKIP LOCKED
                )
                """);

            assertThat(claimed).isZero();
            assertThat(scalar(connection, "SELECT attempts FROM payment_gateway_webhook_events WHERE id='recovery-invalid-1'")).isEqualTo(0);
        }
    }

    private void migrate() {
        Flyway flyway = Flyway.configure()
            .dataSource(POSTGRESQL_CONTAINER.getJdbcUrl(), POSTGRESQL_CONTAINER.getUsername(), POSTGRESQL_CONTAINER.getPassword())
            .locations("classpath:db/migration")
            .cleanDisabled(false)
            .load();
        flyway.clean();
        flyway.migrate();
        flyway.validate();
    }

    private Connection connection() throws SQLException {
        return java.sql.DriverManager.getConnection(
            POSTGRESQL_CONTAINER.getJdbcUrl(),
            POSTGRESQL_CONTAINER.getUsername(),
            POSTGRESQL_CONTAINER.getPassword());
    }

    private boolean hasColumn(Connection connection, String table, String column) throws SQLException {
        try (var statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                 SELECT 1 FROM information_schema.columns
                 WHERE table_schema='public' AND table_name='%s' AND column_name='%s'
                 """.formatted(table,column))) {
            return result.next();
        }
    }

    private Object scalar(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getObject(1);
        }
    }
}
