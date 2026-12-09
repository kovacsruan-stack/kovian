package com.dev.quikkkk;

import com.dev.quikkkk.integration.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
class FitHubApplicationTests extends AbstractIntegrationTest {

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("app.kovi.domain-federation-secret", () -> "test".repeat(8));
    }

    @Test
    void contextLoads() {
    }
}
