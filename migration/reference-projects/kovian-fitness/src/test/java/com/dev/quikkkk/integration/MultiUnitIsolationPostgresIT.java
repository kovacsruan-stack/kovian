package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MultiUnitIsolationPostgresIT extends AbstractIntegrationTest {

    @Test
    void fullSchemaContainsBlock44GuardsAndCurrentMigration() throws Exception {
        Flyway flyway = migrate();

        try (Connection connection = POSTGRESQL_CONTAINER.createConnection("")) {
            assertThat(currentVersion(connection)).isEqualTo("154");
            assertThat(triggerExists(connection, "team_members", "trg_team_member_unit_integrity")).isTrue();
            assertThat(triggerExists(connection, "memberships", "trg_membership_unit_integrity")).isTrue();
            assertThat(triggerExists(connection, "payments", "trg_payment_unit_integrity")).isTrue();
            assertThat(triggerExists(connection, "training_sessions", "trg_training_session_unit_integrity")).isTrue();
            assertThat(functionExists(connection, "enforce_team_member_business_unit_integrity")).isTrue();
            assertThat(functionExists(connection, "enforce_membership_business_unit_integrity")).isTrue();
            assertThat(functionExists(connection, "enforce_payment_business_unit_integrity")).isTrue();
            assertThat(functionExists(connection, "enforce_training_session_business_unit_integrity")).isTrue();
        }

        flyway.validate();
    }

    @Test
    void crossUnitMembershipPaymentAndSessionWritesAreRejectedByPostgres() throws Exception {
        migrate();

        try (Connection connection = POSTGRESQL_CONTAINER.createConnection("")) {
            connection.setAutoCommit(false);
            seedIdentityAndUnits(connection);
            connection.commit();
            connection.setAutoCommit(false);

            String unitA = "unit-a";
            String unitB = "unit-b";
            String clientA = "client-a";
            String trainerA = "trainer-a";
            String trainerB = "trainer-b";
            String membershipA = "membership-a";

            assertThatThrownBy(() -> insertMembership(connection, membershipA, clientA, trainerB, unitA))
                    .isInstanceOf(SQLException.class);

            connection.rollback();
            connection.setAutoCommit(false);
            assertThatThrownBy(() -> insertPayment(connection, "payment-a", clientA, membershipA, unitB))
                    .isInstanceOf(SQLException.class);

            connection.rollback();
            connection.setAutoCommit(false);
            assertThatThrownBy(() -> insertSession(connection, "session-a", trainerB, unitA))
                    .isInstanceOf(SQLException.class);

            connection.rollback();
        }
    }

    private Flyway migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(POSTGRESQL_CONTAINER.getJdbcUrl(), POSTGRESQL_CONTAINER.getUsername(), POSTGRESQL_CONTAINER.getPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
        flyway.validate();
        return flyway;
    }

    private void seedIdentityAndUnits(Connection c) throws SQLException {
        execute(c, "INSERT INTO users(id,user_email,user_password,user_enabled,created_date,created_by) VALUES " +
                "('owner-a','owner-a@test','x',true,CURRENT_TIMESTAMP,'TEST')," +
                "('owner-b','owner-b@test','x',true,CURRENT_TIMESTAMP,'TEST')," +
                "('client-user','client@test','x',true,CURRENT_TIMESTAMP,'TEST')");
        execute(c, "INSERT INTO trainer_profiles(id,first_name,last_name,active,user_id,created_date,created_by) VALUES " +
                "('trainer-a','A','Trainer',true,'owner-a',CURRENT_TIMESTAMP,'TEST')," +
                "('trainer-b','B','Trainer',true,'owner-b',CURRENT_TIMESTAMP,'TEST')");
        execute(c, "INSERT INTO business_units(id,owner_user_id,name,timezone,active) VALUES " +
                "('unit-a','owner-a','Unit A','America/Sao_Paulo',true)," +
                "('unit-b','owner-b','Unit B','America/Sao_Paulo',true)");
        execute(c, "INSERT INTO client_profiles(id,first_name,last_name,active,user_id,created_date,created_by,business_unit_id) VALUES " +
                "('client-a','Client','A',true,'client-user',CURRENT_TIMESTAMP,'TEST','unit-a')");
        execute(c, "INSERT INTO memberships(id,membership_type,membership_status,start_date,end_date,visits_left,duration_months,client_id,created_date,created_by,trainer_id,business_unit_id) VALUES " +
                "('membership-a','VISITS','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+INTERVAL '30 days',10,1,'client-a',CURRENT_TIMESTAMP,'TEST','trainer-a','unit-a')");
    }

    private void insertMembership(Connection c, String id, String client, String trainer, String unit) throws SQLException {
        execute(c, "INSERT INTO memberships(id,membership_type,membership_status,start_date,end_date,visits_left,duration_months,client_id,created_date,created_by,trainer_id,business_unit_id) " +
                "VALUES ('"+id+"','VISITS','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+INTERVAL '30 days',10,1,'"+client+"',CURRENT_TIMESTAMP,'TEST','"+trainer+"','"+unit+"')");
    }

    private void insertPayment(Connection c, String id, String client, String membership, String unit) throws SQLException {
        execute(c, "INSERT INTO payments(id,amount,currency,payment_status,payment_date,client_id,membership_id,created_date,created_by,business_unit_id) " +
                "VALUES ('"+id+"',100,'BRL','PAID',CURRENT_TIMESTAMP,'"+client+"','"+membership+"',CURRENT_TIMESTAMP,'TEST','"+unit+"')");
    }

    private void insertSession(Connection c, String id, String trainer, String unit) throws SQLException {
        execute(c, "INSERT INTO training_sessions(id,training_type,start_time,end_time,max_participants,training_status,trainer_id,created_date,created_by,business_unit_id) " +
                "VALUES ('"+id+"','PERSONAL',CURRENT_TIMESTAMP+INTERVAL '1 day',CURRENT_TIMESTAMP+INTERVAL '1 day 1 hour',1,'SCHEDULED','"+trainer+"',CURRENT_TIMESTAMP,'TEST','"+unit+"')");
    }

    private void execute(Connection c, String sql) throws SQLException {
        try (PreparedStatement statement = c.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }

    private String currentVersion(Connection c) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1");
             ResultSet rs = s.executeQuery()) {
            assertThat(rs.next()).isTrue();
            return rs.getString(1);
        }
    }

    private boolean triggerExists(Connection c, String table, String trigger) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "SELECT EXISTS (SELECT 1 FROM pg_trigger t JOIN pg_class r ON r.oid=t.tgrelid WHERE r.relname=? AND t.tgname=?)")) {
            s.setString(1, table);
            s.setString(2, trigger);
            try (ResultSet rs=s.executeQuery()){rs.next();return rs.getBoolean(1);}
        }
    }

    private boolean functionExists(Connection c, String function) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "SELECT EXISTS (SELECT 1 FROM pg_proc WHERE proname=?)")) {
            s.setString(1, function);
            try (ResultSet rs=s.executeQuery()){rs.next();return rs.getBoolean(1);}
        }
    }
}
