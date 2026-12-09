package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CriticalFlowConcurrencyPostgresIT extends AbstractIntegrationTest {

    @Test
    void concurrentBookingsCannotExceedSessionCapacity() throws Exception {
        migrate();
        seedCore("capacity");

        String sessionId = "session-capacity";
        String clientA = "client-capacity-a";
        String clientB = "client-capacity-b";

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        try {
            Future<Boolean> first = executor.submit(() -> insertBookingAndCommit(sessionId, clientA, barrier));
            Future<Boolean> second = executor.submit(() -> insertBookingAndCommit(sessionId, clientB, barrier));

            boolean firstCommitted = first.get(20, TimeUnit.SECONDS);
            boolean secondCommitted = second.get(20, TimeUnit.SECONDS);

            assertThat(List.of(firstCommitted, secondCommitted)).containsExactlyInAnyOrder(true, false);

            try (Connection c = connection()) {
                assertThat(count(c, "SELECT COUNT(*) FROM training_client WHERE training_id='session-capacity'")).isEqualTo(1);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void attendanceCannotBeCommittedWithoutBooking() throws Exception {
        migrate();
        seedCore("attendance");

        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertAttendance(c, "attendance-invalid", "client-attendance-a", "session-attendance");
            assertThatThrownBy(c::commit)
                    .isInstanceOf(SQLException.class);
            c.rollback();
        }

        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertBooking(c, "session-attendance", "client-attendance-a");
            insertAttendance(c, "attendance-valid", "client-attendance-a", "session-attendance");
            c.commit();

            assertThat(count(c, "SELECT COUNT(*) FROM attendances WHERE id='attendance-valid'")).isEqualTo(1);
        }
    }

    @Test
    void concurrentWorkoutExecutionCreatesOnlyOneOpenSessionForAssignmentSlot() throws Exception {
        migrate();
        seedWorkout("execution");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        try {
            Future<Boolean> first = executor.submit(() -> insertExecutionAndCommit("execution-a", barrier));
            Future<Boolean> second = executor.submit(() -> insertExecutionAndCommit("execution-b", barrier));

            boolean firstCommitted = first.get(20, TimeUnit.SECONDS);
            boolean secondCommitted = second.get(20, TimeUnit.SECONDS);

            assertThat(List.of(firstCommitted, secondCommitted)).containsExactlyInAnyOrder(true, false);

            try (Connection c = connection()) {
                assertThat(count(c, "SELECT COUNT(*) FROM workout_execution_sessions " +
                        "WHERE client_workout_plan_id='cwp-execution' AND week_number=1 AND session_number=1 " +
                        "AND status IN ('ACTIVE','PAUSED')")).isEqualTo(1);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void paymentGatewayIdempotencyKeyCannotBeReused() throws Exception {
        migrate();
        seedCore("payment");
        seedPayment("payment");

        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertIdempotencyPayment(c, "payment-gateway-a", "gateway-key-1");
            c.commit();

            assertThatThrownBy(() -> {
                c.setAutoCommit(false);
                insertIdempotencyPayment(c, "payment-gateway-b", "gateway-key-1");
                c.commit();
            }).isInstanceOf(SQLException.class);

            c.rollback();
            assertThat(count(c, "SELECT COUNT(*) FROM payment_gateway_transactions WHERE idempotency_key='gateway-key-1'")).isEqualTo(1);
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
        return POSTGRESQL_CONTAINER.createConnection("");
    }

    private boolean insertBookingAndCommit(String sessionId, String clientId, CyclicBarrier barrier) {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertBooking(c, sessionId, clientId);
            barrier.await(10, TimeUnit.SECONDS);
            c.commit();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean insertExecutionAndCommit(String id, CyclicBarrier barrier) {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertExecution(c, id);
            barrier.await(10, TimeUnit.SECONDS);
            c.commit();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private void seedCore(String suffix) throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            String owner = "owner-" + suffix;
            execute(c, "INSERT INTO users(id,user_email,user_password,user_enabled,created_date,created_by) VALUES " +
                    "('" + owner + "','" + owner + "@test','x',true,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO users(id,user_email,user_password,user_enabled,created_date,created_by) VALUES " +
                    "('user-" + suffix + "-a','" + suffix + "-a@test','x',true,CURRENT_TIMESTAMP,'TEST')," +
                    "('user-" + suffix + "-b','" + suffix + "-b@test','x',true,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO trainer_profiles(id,first_name,last_name,active,user_id,created_date,created_by) VALUES " +
                    "('trainer-" + suffix + "','Trainer','" + suffix + "',true,'" + owner + "',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO business_units(id,owner_user_id,name,timezone,active) VALUES " +
                    "('unit-" + suffix + "','" + owner + "','Unit " + suffix + "','America/Sao_Paulo',true)");
            execute(c, "INSERT INTO client_profiles(id,first_name,last_name,active,user_id,created_date,created_by,business_unit_id) VALUES " +
                    "('client-" + suffix + "-a','Client','A',true,'user-" + suffix + "-a',CURRENT_TIMESTAMP,'TEST','unit-" + suffix + "')," +
                    "('client-" + suffix + "-b','Client','B',true,'user-" + suffix + "-b',CURRENT_TIMESTAMP,'TEST','unit-" + suffix + "')");
            execute(c, "INSERT INTO training_sessions(id,training_type,start_time,end_time,max_participants,training_status,trainer_id,created_date,created_by,business_unit_id) VALUES " +
                    "('session-" + suffix + "','PERSONAL',CURRENT_TIMESTAMP+INTERVAL '1 day',CURRENT_TIMESTAMP+INTERVAL '1 day 1 hour',1,'SCHEDULED','trainer-" + suffix + "',CURRENT_TIMESTAMP,'TEST','unit-" + suffix + "')");
            c.commit();
        }
    }

    private void seedWorkout(String suffix) throws SQLException {
        seedCore(suffix);
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            execute(c, "INSERT INTO exercises(id,name,category,primary_muscle_group,active,created_date,created_by) VALUES " +
                    "('exercise-" + suffix + "','Exercise','STRENGTH','GENERAL',true,CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO workout_plans(id,name,difficulty_level,active,trainer_id,created_date,created_by) VALUES " +
                    "('plan-" + suffix + "','Plan','INTERMEDIATE',true,'trainer-" + suffix + "',CURRENT_TIMESTAMP,'TEST')");
            execute(c, "INSERT INTO client_workout_plans(id,client_id,workout_plan_id,assigned_date,status,created_date,created_by) VALUES " +
                    "('cwp-" + suffix + "','client-" + suffix + "-a','plan-" + suffix + "',CURRENT_TIMESTAMP,'ACTIVE',CURRENT_TIMESTAMP,'TEST')");
            c.commit();
        }
    }


    private void seedPayment(String suffix) throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            execute(c, "INSERT INTO memberships(id,membership_type,membership_status,start_date,end_date,visits_left,duration_months,client_id,created_date,created_by,trainer_id,business_unit_id) VALUES " +
                    "('membership-" + suffix + "','VISITS','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+INTERVAL '30 days',10,1,'client-" + suffix + "-a',CURRENT_TIMESTAMP,'TEST','trainer-" + suffix + "','unit-" + suffix + "')");
            execute(c, "INSERT INTO payments(id,amount,currency,payment_status,payment_date,client_id,membership_id,created_date,created_by,business_unit_id) VALUES " +
                    "('payment-" + suffix + "-base',100,'BRL','PENDING',CURRENT_TIMESTAMP,'client-" + suffix + "-a','membership-" + suffix + "',CURRENT_TIMESTAMP,'TEST','unit-" + suffix + "')");
            c.commit();
        }
    }

    private void insertBooking(Connection c, String sessionId, String clientId) throws SQLException {
        execute(c, "INSERT INTO training_client(training_id,client_id) VALUES ('" + sessionId + "','" + clientId + "')");
    }

    private void insertAttendance(Connection c, String id, String clientId, String sessionId) throws SQLException {
        execute(c, "INSERT INTO attendances(id,check_in_time,client_id,session_id,created_date,created_by) " +
                "VALUES ('" + id + "',CURRENT_TIMESTAMP,'" + clientId + "','" + sessionId + "',CURRENT_TIMESTAMP,'TEST')");
    }

    private void insertExecution(Connection c, String id) throws SQLException {
        execute(c, "INSERT INTO workout_execution_sessions(id,client_workout_plan_id,week_number,session_number,status,started_at,created_date,created_by) " +
                "VALUES ('" + id + "','cwp-execution',1,1,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,'TEST')");
    }

    private void insertIdempotencyPayment(Connection c, String id, String key) throws SQLException {
        execute(c, "INSERT INTO payment_gateway_transactions(id,payment_id,provider,idempotency_key,status) " +
                "VALUES ('" + id + "','payment-payment-base','TEST','" + key + "','CREATED')");
    }

    private void execute(Connection c, String sql) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }

    private long count(Connection c, String sql) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement(sql);
             var rs = statement.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
