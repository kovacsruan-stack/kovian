package com.kovian.api.kovi;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeminiServiceTest {

    @Mock
    private HttpClient mockHttpClient;

    @Mock
    private HttpResponse<String> mockResponse;

    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
    }

    @Test
    void whenUnconfiguredReturnsUnconfiguredStatus() {
        GeminiService service = new GeminiService("", "gemini-3.8-flash", false, 5000, mapper, mockHttpClient);

        assertFalse(service.isConfigured());
        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar Ana Paula");

        assertEquals(GeminiExtractionResult.Status.UNCONFIGURED, result.status());
        assertNull(result.customerDraft());
        verifyNoInteractions(mockHttpClient);
    }

    @Test
    void whenDisabledEvenWithApiKeyReturnsUnconfiguredStatus() {
        GeminiService service = new GeminiService("test-api-key", "gemini-3.8-flash", false, 5000, mapper, mockHttpClient);

        assertFalse(service.isConfigured());
        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar Carlos");

        assertEquals(GeminiExtractionResult.Status.UNCONFIGURED, result.status());
        assertNull(result.customerDraft());
        verifyNoInteractions(mockHttpClient);
    }

    @Test
    void whenBlankApiKeyReturnsUnconfiguredStatus() {
        GeminiService service = new GeminiService("   ", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        assertFalse(service.isConfigured());
        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar Carlos");

        assertEquals(GeminiExtractionResult.Status.UNCONFIGURED, result.status());
        verifyNoInteractions(mockHttpClient);
    }

    @Test
    void whenBlankPromptReturnsFailedStatus() {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        GeminiExtractionResult result = service.extractCustomerIntent("   ");
        assertEquals(GeminiExtractionResult.Status.FAILED, result.status());
        verifyNoInteractions(mockHttpClient);
    }

    @Test
    void defaultConstructorUsesGemini25Flash() {
        GeminiService service = new GeminiService("test-key", null, true, 5000, mapper, mockHttpClient);
        assertEquals("gemini-3.8-flash", service.getModel());

        GeminiService serviceBlank = new GeminiService("test-key", "  ", true, 5000, mapper, mockHttpClient);
        assertEquals("gemini-3.8-flash", serviceBlank.getModel());
    }

    @Test
    void whenSuccessfulExtractsCustomerDraftFromJsonWithHeaderAuth() throws Exception {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        String geminiJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\\"fullName\\": \\"Mariana Rios\\", \\"email\\": \\"mariana@exemplo.com\\", \\"phone\\": \\"11987654321\\", \\"notes\\": \\"Interesse em massagem\\"}"
                      }
                    ]
                  }
                }
              ]
            }
            """;

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(geminiJson);
        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        doReturn(mockResponse).when(mockHttpClient).send(requestCaptor.capture(), any());

        GeminiExtractionResult result = service.extractCustomerIntent("Cadastre a cliente Mariana Rios com email mariana@exemplo.com e tel 11987654321");

        assertEquals(GeminiExtractionResult.Status.SUCCESS, result.status());
        assertNotNull(result.customerDraft());
        assertEquals("Mariana Rios", result.customerDraft().fullName());
        assertEquals("mariana@exemplo.com", result.customerDraft().email());
        assertEquals("11987654321", result.customerDraft().phone());
        assertEquals("Interesse em massagem", result.customerDraft().notes());

        HttpRequest capturedRequest = requestCaptor.getValue();
        assertEquals("test-key", capturedRequest.headers().firstValue("x-goog-api-key").orElse(null));
        assertNull(capturedRequest.uri().getQuery());
        assertTrue(capturedRequest.uri().toString().contains("gemini-3.8-flash"));
    }

    @Test
    void whenRateLimitedReturnsRateLimitedStatus() throws Exception {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        when(mockResponse.statusCode()).thenReturn(429);
        doReturn(mockResponse).when(mockHttpClient).send(any(HttpRequest.class), any());

        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar novo cliente");

        assertEquals(GeminiExtractionResult.Status.RATE_LIMITED, result.status());
        assertNull(result.customerDraft());
        assertTrue(result.errorMessage().contains("Limite de requisições"));
    }

    @Test
    void whenUnexpectedApiErrorReturnsFailedStatusWithoutLeakingKey() throws Exception {
        GeminiService service = new GeminiService("test-secret-key-12345", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        when(mockResponse.statusCode()).thenReturn(503);
        doReturn(mockResponse).when(mockHttpClient).send(any(HttpRequest.class), any());

        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar novo cliente");

        assertEquals(GeminiExtractionResult.Status.FAILED, result.status());
        assertNull(result.customerDraft());
        assertTrue(result.errorMessage().contains("status 503"));
        assertFalse(result.errorMessage().contains("test-secret-key-12345"));
    }

    @Test
    void whenNetworkErrorReturnsFailedStatusGracefully() throws Exception {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        when(mockHttpClient.send(any(HttpRequest.class), any())).thenThrow(new IOException("Connection reset by peer"));

        GeminiExtractionResult result = service.extractCustomerIntent("Cadastrar novo cliente");

        assertEquals(GeminiExtractionResult.Status.FAILED, result.status());
        assertNull(result.customerDraft());
        assertTrue(result.errorMessage().contains("conectividade") || result.errorMessage().contains("Falha de rede"));
    }

    @Test
    void whenPaymentDataPresentSanitizesPrompt() {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        String promptWithCard = "Cliente quer pagar com cartão 4532 1123 4567 8901 urgente";
        String sanitized = service.sanitizePrompt(promptWithCard);

        assertFalse(sanitized.contains("4532 1123 4567 8901"));
        assertTrue(sanitized.contains("[DADO_SENSIVEL_REMOVIDO]"));
    }

    @Test
    void whenPromptExceedsLimitTruncatesTo2000Chars() {
        GeminiService service = new GeminiService("test-key", "gemini-3.8-flash", true, 5000, mapper, mockHttpClient);

        String hugePrompt = "a".repeat(2500);
        String sanitized = service.sanitizePrompt(hugePrompt);

        assertEquals(2000, sanitized.length());
    }
}
