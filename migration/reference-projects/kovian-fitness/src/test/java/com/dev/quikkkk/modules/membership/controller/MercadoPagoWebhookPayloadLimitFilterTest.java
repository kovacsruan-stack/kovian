package com.dev.quikkkk.modules.membership.controller;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MercadoPagoWebhookPayloadLimitFilterTest {

    @Test
    void oversizedWebhookIsRejectedAtHttpBoundary() throws Exception {
        var filter = new MercadoPagoWebhookPayloadLimitFilter();
        var request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/payment-gateway/webhooks/mercadopago");
        request.setContent(new byte[(int) MercadoPagoWebhookPayloadLimitFilter.MAX_BYTES + 1]);
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        verifyNoInteractions(chain);
    }

    @Test
    void unrelatedEndpointIsNotLimitedByThisFilter() throws Exception {
        var filter = new MercadoPagoWebhookPayloadLimitFilter();
        var request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/payment-gateway/checkout");
        request.addHeader("Content-Length", String.valueOf(MercadoPagoWebhookPayloadLimitFilter.MAX_BYTES + 1));
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }
}
