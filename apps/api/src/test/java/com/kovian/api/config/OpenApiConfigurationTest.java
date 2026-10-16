package com.kovian.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

class OpenApiConfigurationTest {
    @Test
    void documentsApiAndAdvertisesBearerAuthentication() {
        OpenAPI openAPI = new OpenApiConfiguration().kovianOpenAPI();

        assertEquals("KOVIAN API", openAPI.getInfo().getTitle());
        assertEquals("v1", openAPI.getInfo().getVersion());
        assertNotNull(openAPI.getComponents());
        assertEquals("bearer", openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
        assertTrue(openAPI.getSecurity().stream()
            .anyMatch(requirement -> requirement.containsKey("bearerAuth")));
    }

    @Test
    void configurationIsExplicitlyOptIn() {
        ConditionalOnProperty condition = OpenApiConfiguration.class
            .getAnnotation(ConditionalOnProperty.class);

        assertNotNull(condition);
        assertEquals("kovian.api-docs.enabled", condition.name()[0]);
        assertEquals("true", condition.havingValue());
        assertFalse(condition.matchIfMissing());
    }
}
