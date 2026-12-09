package com.kovian.api.whatsapp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class EvolutionApiClientTest {

    @Test
    void isDefaultDisabledWhenFlagIsFalse() {
        EvolutionApiClient client = new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "api-key-secret",
            "studio-rk",
            false
        );
        assertFalse(client.isConfigured());
        assertThrows(IllegalStateException.class, () -> client.sendText("38999998888", "Hello"));
    }

    @Test
    void isDefaultDisabledWhenParametersAreEmpty() {
        EvolutionApiClient client = new EvolutionApiClient(
            RestClient.builder(),
            "",
            "",
            "",
            false
        );
        assertFalse(client.isConfigured());
    }

    @Test
    void rejectsInvalidBaseUrlWhenEnabled() {
        assertThrows(IllegalStateException.class, () -> new EvolutionApiClient(
            RestClient.builder(),
            "not-a-valid-url",
            "api-key-secret",
            "studio-rk",
            true
        ));

        assertThrows(IllegalStateException.class, () -> new EvolutionApiClient(
            RestClient.builder(),
            "http://external-insecure-host.com",
            "api-key-secret",
            "studio-rk",
            true
        ));

        assertThrows(IllegalStateException.class, () -> new EvolutionApiClient(
            RestClient.builder(),
            "https://user:pass@evolution.example.com",
            "api-key-secret",
            "studio-rk",
            true
        ));

        assertThrows(IllegalStateException.class, () -> new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "api-key-secret",
            "../other-instance",
            true
        ));

        assertThrows(IllegalStateException.class, () -> new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "x".repeat(513),
            "studio-rk",
            true
        ));
    }

    @Test
    void acceptsHttpsOrLocalhostWhenEnabled() {
        EvolutionApiClient clientHttps = new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "api-key-secret",
            "studio-rk",
            true
        );
        assertTrue(clientHttps.isConfigured());

        EvolutionApiClient clientLocal = new EvolutionApiClient(
            RestClient.builder(),
            "http://127.0.0.1:8080",
            "api-key-secret",
            "studio-rk",
            true
        );
        assertTrue(clientLocal.isConfigured());
    }

    @Test
    void normalizesBrazilianMobileNumbersAndRejectsInvalidAreaCodesAndLandlines() {
        assertEquals("5538999998888", EvolutionApiClient.normalizeBrazilianPhone("(38) 99999-8888"));
        assertEquals("5531999998888", EvolutionApiClient.normalizeBrazilianPhone("+55 31 99999-8888"));

        assertThrows(IllegalArgumentException.class, () -> EvolutionApiClient.normalizeBrazilianPhone(null));
        assertThrows(IllegalArgumentException.class, () -> EvolutionApiClient.normalizeBrazilianPhone("123"));
        assertThrows(IllegalArgumentException.class, () -> EvolutionApiClient.normalizeBrazilianPhone("20 99999-8888"));
        assertThrows(IllegalArgumentException.class, () -> EvolutionApiClient.normalizeBrazilianPhone("31 3333-8888"));
        assertThrows(IllegalArgumentException.class, () -> EvolutionApiClient.normalizeBrazilianPhone("123456789012345"));
    }

    @Test
    void rejectsInvalidPhoneNumbersBeforeAttemptingProviderDelivery() {
        EvolutionApiClient client = new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "api-key-secret",
            "studio-rk",
            true
        );

        assertThrows(IllegalArgumentException.class, () -> client.sendText(null, "Test"));
        assertThrows(IllegalArgumentException.class, () -> client.sendText("123", "Test"));
        assertThrows(IllegalArgumentException.class, () -> client.sendText("20 99999-8888", "Test"));
    }

    @Test
    void rejectsEmptyOrOversizedMessages() {
        EvolutionApiClient client = new EvolutionApiClient(
            RestClient.builder(),
            "https://evolution.example.com",
            "api-key-secret",
            "studio-rk",
            true
        );

        assertThrows(IllegalArgumentException.class, () -> client.sendText("38999998888", null));
        assertThrows(IllegalArgumentException.class, () -> client.sendText("38999998888", "   "));
        assertThrows(IllegalArgumentException.class, () -> client.sendText("38999998888", "a".repeat(4097)));
    }
    @Test
    void sendsNormalizedMobileNumberAndApiKeyToEvolutionApi() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> receivedApiKey = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/message/sendText/studio-rk", exchange -> {
            receivedApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"message\":\"accepted\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();

        try {
            EvolutionApiClient client = new EvolutionApiClient(
                RestClient.builder(),
                "http://127.0.0.1:" + server.getAddress().getPort(),
                "test-api-key",
                "studio-rk",
                true
            );

            EvolutionApiClient.SendResult result = client.sendText("(38) 99999-8888", "Olá Studio RK");

            assertTrue(result.acceptedByProvider());
            assertEquals("test-api-key", receivedApiKey.get());
            assertTrue(receivedBody.get().contains("\"number\":\"5538999998888\""));
            assertTrue(receivedBody.get().contains("\"text\":\"Olá Studio RK\""));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsRedirectResponsesWithoutForwardingApiKeyToAnotherHost() throws Exception {
        HttpServer targetServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger redirectedRequests = new AtomicInteger();
        targetServer.createContext("/", exchange -> {
            redirectedRequests.incrementAndGet();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        targetServer.start();

        HttpServer sourceServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        sourceServer.createContext("/message/sendText/studio-rk", exchange -> {
            String location = "http://127.0.0.1:" + targetServer.getAddress().getPort() + "/";
            exchange.getResponseHeaders().set("Location", location);
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        sourceServer.start();

        try {
            EvolutionApiClient client = new EvolutionApiClient(
                RestClient.builder(),
                "http://127.0.0.1:" + sourceServer.getAddress().getPort(),
                "test-api-key",
                "studio-rk",
                true
            );

            assertThrows(
                EvolutionApiClient.EvolutionDeliveryException.class,
                () -> client.sendText("38 99999-8888", "Do not redirect")
            );
            assertEquals(0, redirectedRequests.get());
        } finally {
            sourceServer.stop(0);
            targetServer.stop(0);
        }
    }

    @Test
    void managesInstanceLifecycleEndpointsCleanly() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        java.util.concurrent.atomic.AtomicReference<String> createdBody = new java.util.concurrent.atomic.AtomicReference<>();
        server.createContext("/instance/create", exchange -> {
            createdBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{\"instance\":{\"instanceName\":\"studio-rk\",\"status\":\"created\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, resp.length);
            try (var out = exchange.getResponseBody()) { out.write(resp); }
        });
        server.createContext("/instance/connect/studio-rk", exchange -> {
            byte[] resp = "{\"base64\":\"data:image/png;base64,mockQr\",\"code\":\"mockPairingCode\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            try (var out = exchange.getResponseBody()) { out.write(resp); }
        });
        server.createContext("/instance/connectionState/studio-rk", exchange -> {
            byte[] resp = "{\"instance\":{\"state\":\"open\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            try (var out = exchange.getResponseBody()) { out.write(resp); }
        });
        server.createContext("/instance/logout/studio-rk", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.createContext("/webhook/set/studio-rk", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        try {
            EvolutionApiClient client = new EvolutionApiClient(
                RestClient.builder(),
                "http://127.0.0.1:" + server.getAddress().getPort(),
                "test-key",
                "studio-rk",
                true
            );

            // 1. Create
            var createResult = client.createInstance("studio-rk", "https://kovian.app/webhook");
            assertTrue(createdBody.get().contains("studio-rk"));
            assertTrue(createdBody.get().contains("WHATSAPP-BAILEYS"));

            // 2. Connect
            var connectResult = client.connectInstance("studio-rk");
            assertTrue(connectResult.success());
            assertEquals("data:image/png;base64,mockQr", connectResult.base64Qr());
            assertEquals("mockPairingCode", connectResult.pairingCode());

            // 3. Status
            var stateResult = client.getConnectionState("studio-rk");
            assertTrue(stateResult.connected());
            assertEquals("open", stateResult.state());

            // 4. Logout
            assertTrue(client.logoutInstance("studio-rk"));

            // 5. Webhook
            assertTrue(client.setWebhook("studio-rk", "https://kovian.app/webhook", java.util.List.of("MESSAGES_UPSERT")));
        } finally {
            server.stop(0);
        }
    }
}
