package com.kovian.api.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.context.annotation.Import;
import com.kovian.api.security.SecurityConfig;

@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void reportsServiceHealth() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"))
            .andExpect(jsonPath("$.service").value("kovian-api"))
            .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void deniesTenantBusinessRoutesUntilOidcIsConfigured() throws Exception {
        mockMvc.perform(get("/api/tenants/demo/memberships"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/tenants/demo/sessions"))
            .andExpect(status().isForbidden());
    }

    @Test
    void deniesProtectedRoutesUntilOidcIsConfigured() throws Exception {
        mockMvc.perform(get("/api/private"))
            .andExpect(status().isForbidden());
    }
}
