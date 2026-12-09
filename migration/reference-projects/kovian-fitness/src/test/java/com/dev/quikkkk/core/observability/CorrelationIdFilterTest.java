package com.dev.quikkkk.core.observability;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.slf4j.MDC;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CorrelationIdFilterTest {
 @Test void reusesValidCorrelationIdAndEchoesIt() throws Exception {
  var filter=new CorrelationIdFilter();
  var req=new MockHttpServletRequest();
  var res=new MockHttpServletResponse();
  req.addHeader("X-Correlation-Id","abc-12345");
  FilterChain chain=mock(FilterChain.class);
  filter.doFilter(req,res,chain);
  assertThat(res.getHeader("X-Correlation-Id")).isEqualTo("abc-12345");
  verify(chain).doFilter(req,res);
  assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
 }
 @Test void replacesInvalidCorrelationId() throws Exception {
  var filter=new CorrelationIdFilter();
  var req=new MockHttpServletRequest();
  var res=new MockHttpServletResponse();
  req.addHeader("X-Correlation-Id","bad value");
  FilterChain chain=mock(FilterChain.class);
  filter.doFilter(req,res,chain);
  assertThat(res.getHeader("X-Correlation-Id")).matches("[A-Za-z0-9._:-]{8,100}");
  verify(chain).doFilter(req,res);
 }
 @Test void acceptsRequestIdAsCorrelationFallback() throws Exception {
  var filter=new CorrelationIdFilter();
  var req=new MockHttpServletRequest();
  var res=new MockHttpServletResponse();
  req.addHeader("X-Request-ID","qa-request-123");
  FilterChain chain=mock(FilterChain.class);
  filter.doFilter(req,res,chain);
  assertThat(res.getHeader("X-Correlation-Id")).isEqualTo("qa-request-123");
  assertThat(res.getHeader("X-Request-ID")).isEqualTo("qa-request-123");
  assertThat(res.getHeader("Cache-Control")).isEqualTo("no-store");
  assertThat(res.getHeader("Pragma")).isEqualTo("no-cache");
  verify(chain).doFilter(req,res);
 }
}
