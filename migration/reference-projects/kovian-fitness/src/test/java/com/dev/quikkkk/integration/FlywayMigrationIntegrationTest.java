package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayMigrationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void migrate_CompletesWithoutDuplicateVersionsAndCreatesWorkoutLogPrescriptionLink() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(
                        POSTGRESQL_CONTAINER.getJdbcUrl(),
                        POSTGRESQL_CONTAINER.getUsername(),
                        POSTGRESQL_CONTAINER.getPassword())
                .locations("classpath:db/migration")
                .load();

        flyway.migrate();

        try (Connection connection = POSTGRESQL_CONTAINER.createConnection("")) {
            assertThat(columnExists(connection, "workout_logs", "workout_plan_exercise_id")).isTrue();
            assertThat(indexExists(connection, "idx_wlog_plan_exercise")).isTrue();
            assertThat(columnExists(connection, "storage_objects", "object_key")).isTrue();
            assertThat(indexExists(connection, "idx_storage_objects_unit")).isTrue();
            assertThat(columnExists(connection, "student_files", "client_id")).isTrue();
            assertThat(indexExists(connection, "idx_student_files_client_category")).isTrue();
            assertThat(indexExists(connection, "idx_exercise_media_exercise")).isTrue();
            assertThat(columnExists(connection, "workout_logs", "execution_session_id")).isTrue();
            assertThat(indexExists(connection, "idx_wlog_execution_session")).isTrue();
            assertThat(indexExists(connection, "uq_wlog_execution_prescription")).isTrue();
            assertThat(indexExists(connection, "uq_workout_log_set_number")).isTrue();
            assertThat(columnExists(connection, "workout_feedbacks", "execution_session_id")).isTrue();
            assertThat(indexExists(connection, "idx_workout_feedback_execution")).isTrue();
            assertThat(indexExists(connection, "uq_workout_feedback_execution_session")).isTrue();
            assertThat(functionExists(connection, "assert_workout_plan_not_in_open_execution")).isTrue();
            assertThat(triggerExists(connection, "trg_block_open_execution_plan_exercise_mutation", "workout_plan_exercises")).isTrue();
            assertThat(triggerExists(connection, "trg_block_open_execution_plan_node_mutation", "workout_plan_nodes")).isTrue();
            assertThat(triggerExists(connection, "trg_block_open_execution_progression_rule_mutation", "workout_progression_rules")).isTrue();

            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT version FROM flyway_schema_history WHERE version = ?")) {
                statement.setString(1, "160");
                try (ResultSet resultSet = statement.executeQuery()) {
                    assertThat(resultSet.next()).isTrue();
                }
            }
        }

        flyway.validate();
    }

    private boolean columnExists(Connection connection, String table, String column) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM information_schema.columns " +
                "WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?")) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean functionExists(Connection connection, String functionName) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace " +
                "WHERE n.nspname=current_schema() AND p.proname=?")) {
            statement.setString(1, functionName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean triggerExists(Connection connection, String triggerName, String tableName) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_trigger t JOIN pg_class c ON c.oid=t.tgrelid " +
                "WHERE c.relname=? AND t.tgname=? AND NOT t.tgisinternal")) {
            statement.setString(1, tableName);
            statement.setString(2, triggerName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean indexExists(Connection connection, String indexName) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_indexes WHERE schemaname = current_schema() AND indexname = ?")) {
            statement.setString(1, indexName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}
