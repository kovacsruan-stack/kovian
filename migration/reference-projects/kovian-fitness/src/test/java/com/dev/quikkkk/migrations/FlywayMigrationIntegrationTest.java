package com.dev.quikkkk.migrations;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.assertThat;
class FlywayMigrationIntegrationTest {
 @Test
 void allPostgresMigrationsApplyFromEmptyDatabase() {
  try (var postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
   postgres.start();
   var result = Flyway.configure()
    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
    .locations("classpath:db/migration")
    .validateMigrationNaming(true)
    .load()
    .migrate();
   assertThat(result.success).isTrue();
   assertThat(result.migrationsExecuted).isGreaterThan(0);
  }
 }
}