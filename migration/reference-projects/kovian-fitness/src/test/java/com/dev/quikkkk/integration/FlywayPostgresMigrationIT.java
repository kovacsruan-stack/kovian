package com.dev.quikkkk.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@Tag("integration")
class FlywayPostgresMigrationIT {
 @Container
 static final PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:16-alpine")
   .withDatabaseName("teamrk").withUsername("test").withPassword("test");

 @Test
 void allMigrationsApplyAgainstPostgres(){
  var result=Flyway.configure()
    .dataSource(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword())
    .locations("classpath:db/migration")
    .cleanDisabled(false)
    .load().migrate();
  assertThat(result.success).isTrue();
  assertThat(result.migrationsExecuted).isGreaterThan(0);
  assertThat(result.targetSchemaVersion.toString()).isEqualTo("160");
  Flyway.configure()
    .dataSource(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword())
    .locations("classpath:db/migration")
    .cleanDisabled(false)
    .load()
    .validate();
 }
}
