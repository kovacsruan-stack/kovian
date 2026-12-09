package com.kovian.api.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import com.kovian.api.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void reportsServiceHealthWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"))
            .andExpect(jsonPath("$.service").value("kovian-api"))
            .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void deniesProtectedRoutesUntilOidcIsConfigured() throws Exception {
        mockMvc.perform(get("/api/private"))
            .andExpect(status().isForbidden());
    }
    @Test
    void deniesUnauthenticatedUpdateTelemetryAndHistory() throws Exception {
        mockMvc.perform(post("/api/updates/installations")
                .contentType(APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/updates/history").param("tenantId", "00000000-0000-0000-0000-000000000001"))
            .andExpect(status().isForbidden());
    }
}
