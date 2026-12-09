package com.dev.quikkkk.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class ProductionDatabaseConfigurationContractTest {

    @Test
    void acceptsStandardRailwayDatabaseVariableNames() throws Exception {
        String yaml = Files.readString(
                Path.of("src/main/resources/application-prod.yaml"));

        assertTrue(yaml.contains("SPRING_DATASOURCE_URL"));
        assertTrue(yaml.contains("DATABASE_URL"));
        assertTrue(yaml.contains("SPRING_DATASOURCE_USERNAME"));
        assertTrue(yaml.contains("DATABASE_USERNAME"));
        assertTrue(yaml.contains("SPRING_DATASOURCE_PASSWORD"));
        assertTrue(yaml.contains("DATABASE_PASSWORD"));
    }
    @Test
    void isolatesProductionPersistenceInFitnessSchema() throws Exception {
        String yaml = Files.readString(Path.of("src/main/resources/application-prod.yaml"));

        assertTrue(yaml.contains("default_schema: ${DB_SCHEMA:fitness}"));
        assertTrue(yaml.contains("default-schema: ${DB_SCHEMA:fitness}"));
        assertTrue(yaml.contains("schemas: ${DB_SCHEMA:fitness}"));
        assertTrue(yaml.contains("create-schemas: true"));
    }

}
