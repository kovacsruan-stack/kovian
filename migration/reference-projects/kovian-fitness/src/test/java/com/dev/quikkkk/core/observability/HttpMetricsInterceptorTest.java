package com.dev.quikkkk.core.observability;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class HttpMetricsInterceptorTest {
 @Test void recordsLowCardinalityTimerAndAuditsServerError() throws Exception {
  var registry=new SimpleMeterRegistry();
  var audit=mock(OperationalAuditService.class);
  var interceptor=new HttpMetricsInterceptor(registry,audit);
  var req=new MockHttpServletRequest("POST","/api/v1/test");
  var res=new MockHttpServletResponse();
  req.setAttribute(org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/api/v1/test");
  interceptor.preHandle(req,res,new Object());
  res.setStatus(500);
  interceptor.afterCompletion(req,res,new Object(),null);
  assertThat(registry.get("teamrk.http.server").timer().count()).isEqualTo(1);
  verify(audit).record(eq("HTTP"),eq("REQUEST_DEGRADED"),eq("ERROR"),anyLong(),eq("POST /api/v1/test"));
 }
}
