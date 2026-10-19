package com.kovian.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DatabaseConnectionUrlNormalizerTest {

    @Test
    void normalizesRenderExternalPostgresUrl() {
        String renderUrl = "postgres://kovian_user:SecretP%40ss99@dpg-cu1234567890-a.oregon-postgres.render.com/kovian_prod";
        var config = DatabaseConnectionUrlNormalizer.normalize(renderUrl, "fallback_user", "fallback_pass");

        assertEquals("jdbc:postgresql://dpg-cu1234567890-a.oregon-postgres.render.com:5432/kovian_prod?sslmode=require", config.jdbcUrl());
        assertEquals("kovian_user", config.username());
        assertEquals("SecretP@ss99", config.password());
    }

    @Test
    void normalizesRenderInternalPostgresUrlWithExplicitPort() {
        String internalUrl = "postgresql://kovian_internal:p4ssw0rd@dpg-cu1234567890-a:5432/kovian_db";
        var config = DatabaseConnectionUrlNormalizer.normalize(internalUrl, "fallback_user", "fallback_pass");

        assertEquals("jdbc:postgresql://dpg-cu1234567890-a:5432/kovian_db?sslmode=require", config.jdbcUrl());
        assertEquals("kovian_internal", config.username());
        assertEquals("p4ssw0rd", config.password());
    }

    @Test
    void preservesExistingValidJdbcUrlAndFallbackCredentials() {
        String jdbcUrl = "jdbc:postgresql://localhost:5434/kovian?stringtype=unspecified";
        var config = DatabaseConnectionUrlNormalizer.normalize(jdbcUrl, "kovian_local", "local_secret");

        assertEquals("jdbc:postgresql://localhost:5434/kovian?stringtype=unspecified", config.jdbcUrl());
        assertEquals("kovian_local", config.username());
        assertEquals("local_secret", config.password());
    }

    @Test
    void preservesExplicitQueryParametersAndExistingSslMode() {
        String customUrl = "postgres://app_user:app_pass@pg-cloud.internal:5432/kovian?sslmode=verify-full&sslrootcert=/etc/ssl/ca.crt";
        var config = DatabaseConnectionUrlNormalizer.normalize(customUrl, null, null);

        assertTrue(config.jdbcUrl().startsWith("jdbc:postgresql://pg-cloud.internal:5432/kovian?"));
        assertTrue(config.jdbcUrl().contains("sslmode=verify-full"));
        assertTrue(config.jdbcUrl().contains("sslrootcert=/etc/ssl/ca.crt"));
        assertEquals("app_user", config.username());
        assertEquals("app_pass", config.password());
    }

    @Test
    void handlesNullOrBlankGracefully() {
        var nullConfig = DatabaseConnectionUrlNormalizer.normalize(null, "default_user", "default_pass");
        assertNull(nullConfig.jdbcUrl());
        assertEquals("default_user", nullConfig.username());

        var blankConfig = DatabaseConnectionUrlNormalizer.normalize("   ", "default_user", "default_pass");
        assertEquals("   ", blankConfig.jdbcUrl());
        assertEquals("default_user", blankConfig.username());
    }

    @Test
    void toJdbcUrlHelperReturnsValidJdbcUrl() {
        String renderUrl = "postgres://admin:pass@db.render.com/prod";
        String jdbcUrl = DatabaseConnectionUrlNormalizer.toJdbcUrl(renderUrl);
        assertEquals("jdbc:postgresql://db.render.com:5432/prod?sslmode=require", jdbcUrl);
    }
}
