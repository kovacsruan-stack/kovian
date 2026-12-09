package com.dev.quikkkk.core.idempotency;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ApiIdempotencyFilterTest {

    @Test
    void mutationWithoutKeyPassesThrough() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", null);
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(service);
    }

    @Test
    void invalidKeyIsRejectedBeforeBusinessHandler() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "bad key");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(400);
        verifyNoInteractions(chain);
        verifyNoInteractions(service);
    }

    @Test
    void completedKeyReturnsConflictWithoutExecutingBusinessHandler() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        when(service.claim(anyString(), anyString(), eq("POST"), eq("/api/v1/test"), any()))
            .thenReturn(ApiIdempotencyService.Claim.COMPLETED);

        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "key-12345");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getHeader("X-Idempotency-Status")).isEqualTo("COMPLETED");
        verifyNoInteractions(chain);
    }

    @Test
    void conflictForDifferentOperationReturnsConflict() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        when(service.claim(anyString(), anyString(), eq("POST"), eq("/api/v1/test"), any()))
            .thenReturn(ApiIdempotencyService.Claim.CONFLICT);

        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "key-12345");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getHeader("X-Idempotency-Status")).isEqualTo("CONFLICT");
        verifyNoInteractions(chain);
    }

    @Test
    void successfulBusinessResponseCompletesClaim() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        when(service.claim(anyString(), anyString(), eq("POST"), eq("/api/v1/test"), any()))
            .thenReturn(ApiIdempotencyService.Claim.ACQUIRED);

        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "key-12345");
        var response = new MockHttpServletResponse();
        var chain = (FilterChain) (req, res) -> ((MockHttpServletResponse) res).setStatus(201);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(201);
        verify(service).complete("key-12345", "user:42", 201);
        verify(service, never()).fail(anyString(), anyString());
    }

    @Test
    void serverErrorMarksClaimFailedSoCallerCanRetry() throws Exception {
        var service = mock(ApiIdempotencyService.class);
        when(service.claim(anyString(), anyString(), eq("POST"), eq("/api/v1/test"), any()))
            .thenReturn(ApiIdempotencyService.Claim.ACQUIRED);

        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "key-12345");
        var response = new MockHttpServletResponse();
        var chain = (FilterChain) (req, res) -> ((MockHttpServletResponse) res).setStatus(503);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(503);
        verify(service).fail("key-12345", "user:42");
        verify(service, never()).complete(anyString(), anyString(), anyInt());
    }

    @Test
    void exceptionMarksClaimFailedAndPropagates() {
        var service = mock(ApiIdempotencyService.class);
        when(service.claim(anyString(), anyString(), eq("POST"), eq("/api/v1/test"), any()))
            .thenReturn(ApiIdempotencyService.Claim.ACQUIRED);

        var filter = new ApiIdempotencyFilter(service);
        var request = request("POST", "key-12345");
        var response = new MockHttpServletResponse();
        var failure = new IOException("boom");
        var chain = (FilterChain) (req, res) -> { throw failure; };

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> filter.doFilter(request, response, chain))
            .isSameAs(failure);

        verify(service).fail("key-12345", "user:42");
    }

    private MockHttpServletRequest request(String method, String key) {
        var request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI("/api/v1/test");
        request.setRemoteAddr("127.0.0.1");
        request.setUserPrincipal((Principal) () -> "42");
        if (key != null) {
            request.addHeader(ApiIdempotencyFilter.HEADER, key);
        }
        return request;
    }
}
