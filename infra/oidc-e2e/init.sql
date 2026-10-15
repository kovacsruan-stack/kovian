-- Isolate Keycloak's Liquibase tables from the API's Flyway-managed public schema.
CREATE SCHEMA keycloak AUTHORIZATION kovian_e2e;
