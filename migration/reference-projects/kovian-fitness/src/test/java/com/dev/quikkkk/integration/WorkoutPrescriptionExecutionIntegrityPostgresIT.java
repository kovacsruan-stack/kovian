package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkoutPrescriptionExecutionIntegrityPostgresIT extends AbstractIntegrationTest {

    @Test
    void prescriptionCannotBeMutatedWhileExecutionIsOpen() throws Exception {
        migrate();
        seed();

        try (Connection connection = connection()) {
            assertThatThrownBy(() -> executeAndCommit(connection,
                    "UPDATE workout_plan_exercises SET sets=5 WHERE id='wpe-immutable'"))
                    .isInstanceOf(SQLException.class);
        }

        try (Connection connection = connection()) {
            assertThatThrownBy(() -> executeAndCommit(connection,
                    "INSERT INTO workout_plan_exercises(id,workout_plan_id,exercise_id,day_number,order_index,created_date,created_by) " +
                    "VALUES('wpe-new','plan-immutable','exercise-2',1,2,CURRENT_TIMESTAMP,'TEST')"))
                    .isInstanceOf(SQLException.class);
        }

        try (Connection connection = connection()) {
            assertThatThrownBy(() -> executeAndCommit(connection,
                    "UPDATE workout_plan_nodes SET name='Mutação bloqueada' WHERE id='node-immutable'"))
                    .isInstanceOf(SQLException.class);
        }

        try (Connection connection = connection()) {
            assertThatThrownBy(() -> executeAndCommit(connection,
                    "UPDATE workout_progression_rules SET target_load_kg=80 WHERE id='rule-immutable'"))
                    .isInstanceOf(SQLException.class);
        }

        try (Connection connection = connection()) {
            connection.setAutoCommit(false);
            connection.prepareStatement(
                    "UPDATE workout_execution_sessions SET status='COMPLETED', completed_at=CURRENT_TIMESTAMP " +
                    "WHERE id='execution-immutable'").executeUpdate();
            connection.commit();
        }

        try (Connection connection = connection()) {
            connection.setAutoCommit(false);
            connection.prepareStatement(
                    "UPDATE workout_plan_exercises SET sets=5 WHERE id='wpe-immutable'").executeUpdate();
            connection.commit();
            assertThat(count(connection, "SELECT sets FROM workout_plan_exercises WHERE id='wpe-immutable'")).isEqualTo(5);
        }
    }

    @Test
    void flywayHistoryContainsSingleV157V158V159AndV160() throws Exception {
        migrate();
        try (Connection connection = connection()) {
            assertThat(count(connection, "SELECT COUNT(*) FROM flyway_schema_history WHERE version='157' AND success=true")).isEqualTo(1);
            assertThat(count(connection, "SELECT COUNT(*) FROM flyway_schema_history WHERE version='158' AND success=true")).isEqualTo(1);
            assertThat(count(connection, "SELECT COUNT(*) FROM flyway_schema_history WHERE version='159' AND success=true")).isEqualTo(1);
            assertThat(count(connection, "SELECT COUNT(*) FROM flyway_schema_history WHERE version='160' AND success=true")).isEqualTo(1);
        }
    }

    @Test
    void executionScopedLogsAndSetsCannotBeDuplicated() throws Exception {
        migrate();
        seed();

        try (Connection connection = connection()) {
            executeAndCommit(connection,
                    "INSERT INTO workout_logs(id,client_workout_plan_id,exercise_id,workout_plan_exercise_id,execution_session_id,workout_date,created_date,created_by) " +
                    "VALUES('log-immutable','assignment-immutable','exercise-1','wpe-immutable','execution-immutable',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,'TEST')");

            assertThatThrownBy(() -> executeAndCommit(connection,
                    "INSERT INTO workout_logs(id,client_workout_plan_id,exercise_id,workout_plan_exercise_id,execution_session_id,workout_date,created_date,created_by) " +
                    "VALUES('log-duplicate','assignment-immutable','exercise-1','wpe-immutable','execution-immutable',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,'TEST')"))
                    .isInstanceOf(SQLException.class);

            executeAndCommit(connection,
                    "INSERT INTO workout_log_sets(id,workout_log_id,set_number,reps_completed,created_date,created_by) " +
                    "VALUES('set-immutable','log-immutable',1,10,CURRENT_TIMESTAMP,'TEST')");

            assertThatThrownBy(() -> executeAndCommit(connection,
                    "INSERT INTO workout_log_sets(id,workout_log_id,set_number,reps_completed,created_date,created_by) " +
                    "VALUES('set-duplicate','log-immutable',1,8,CURRENT_TIMESTAMP,'TEST')"))
                    .isInstanceOf(SQLException.class);
        }
    }

    private void migrate() {
        Flyway.configure()
                .dataSource(POSTGRESQL_CONTAINER.getJdbcUrl(), POSTGRESQL_CONTAINER.getUsername(), POSTGRESQL_CONTAINER.getPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load()
                .migrate();
    }

    private Connection connection() throws SQLException {
        return POSTGRESQL_CONTAINER.createConnection("");
    }

    private void executeAndCommit(Connection connection, String sql) throws SQLException {
        connection.setAutoCommit(false);
        try {
            connection.prepareStatement(sql).executeUpdate();
            connection.commit();
        } catch (SQLException ex) {
            connection.rollback();
            throw ex;
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (var statement = connection.prepareStatement(sql); var rs = statement.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private void seed() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            execute(c, "INSERT INTO users(id,user_email,user_password,user_enabled,created_date,created_by) VALUES " +
                    "('owner-immutable','owner-immutable@test','x',true,CURRENT_TIMESTAMP,'TEST')," +
                    "('client-user-immutable','client-immutable@test','x',true,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO trainer_profiles(id,first_name,last_name,active,user_id,created_date,created_by) VALUES " +
                    "('trainer-immutable','Trainer','Immutable',true,'owner-immutable',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO business_units(id,owner_user_id,name,timezone,active) VALUES " +
                    "('unit-immutable','owner-immutable','Immutable Unit','America/Sao_Paulo',true)");
            execute(c, "INSERT INTO client_profiles(id,first_name,last_name,active,user_id,created_date,created_by,business_unit_id) VALUES " +
                    "('client-immutable','Client','Immutable',true,'client-user-immutable',CURRENT_TIMESTAMP,'TEST','unit-immutable')");
            execute(c, "INSERT INTO exercises(id,name,category,primary_muscle_group,active,created_date,created_by) VALUES " +
                    "('exercise-1','Exercise 1','STRENGTH','CHEST',true,CURRENT_TIMESTAMP,'TEST')," +
                    "('exercise-2','Exercise 2','STRENGTH','BACK',true,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_plans(id,name,difficulty_level,active,is_template,trainer_id,created_date,created_by) VALUES " +
                    "('plan-immutable','Immutable Plan','INTERMEDIATE',true,false,'trainer-immutable',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO client_workout_plans(id,client_id,workout_plan_id,assigned_date,status,created_date,created_by) VALUES " +
                    "('assignment-immutable','client-immutable','plan-immutable',CURRENT_TIMESTAMP,'IN_PROGRESS',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_plan_nodes(id,workout_plan_id,node_type,name,order_index,week_number,session_number,created_date,created_by) VALUES " +
                    "('node-immutable','plan-immutable','SESSION','Sessão 1',0,1,1,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_plan_exercises(id,workout_plan_id,exercise_id,structure_node_id,day_number,order_index,sets,reps,created_date,created_by) VALUES " +
                    "('wpe-immutable','plan-immutable','exercise-1','node-immutable',1,0,3,10,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_progression_rules(id,workout_plan_exercise_id,week_number,target_load_kg,progression_strategy,created_date,created_by) VALUES " +
                    "('rule-immutable','wpe-immutable',1,60,'ADD_LOAD',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_execution_sessions(id,client_workout_plan_id,week_number,session_number,status,started_at,elapsed_seconds,created_date,created_by) VALUES " +
                    "('execution-immutable','assignment-immutable',1,1,'ACTIVE',CURRENT_TIMESTAMP,10,CURRENT_TIMESTAMP,'TEST')");
            c.commit();
        }
    }

    private void execute(Connection c, String sql) throws SQLException {
        try (var statement = c.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
