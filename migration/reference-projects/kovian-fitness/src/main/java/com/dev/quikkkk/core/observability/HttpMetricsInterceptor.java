package com.dev.quikkkk.core.observability;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

@Component
@ConditionalOnBean(MeterRegistry.class)
public class HttpMetricsInterceptor implements HandlerInterceptor {
 private final MeterRegistry meters;
 private final OperationalAuditService audit;
 private static final String SAMPLE="ops.http.timer";
 private static final String STARTED="ops.http.started";
 public HttpMetricsInterceptor(MeterRegistry meters,OperationalAuditService audit){this.meters=meters;this.audit=audit;}
 @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler){
  req.setAttribute(STARTED,System.currentTimeMillis());
  req.setAttribute(SAMPLE,Timer.start(meters)); return true;
 }
 @Override public void afterCompletion(HttpServletRequest req,HttpServletResponse res,Object handler,Exception ex){
  Object raw=req.getAttribute(SAMPLE); if(!(raw instanceof Timer.Sample sample))return;
  Object routeAttribute=req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
  String pattern=routeAttribute==null?"unmatched":String.valueOf(routeAttribute);
  if(pattern.length()>120)pattern="/other";
  String status=Integer.toString(res.getStatus());
  sample.stop(Timer.builder("teamrk.http.server").description("HTTP request latency").tags("method",req.getMethod(),"route",pattern,"status",status).publishPercentileHistogram().register(meters));
  if(ex!=null)meters.counter("teamrk.http.errors","route",pattern,"exception",ex.getClass().getSimpleName()).increment();
  long duration=System.currentTimeMillis()-((Long)req.getAttribute(STARTED));
  if(ex!=null||res.getStatus()>=500||duration>=1000) audit.record("HTTP","REQUEST_DEGRADED",res.getStatus()>=500?"ERROR":"SLOW",duration,req.getMethod()+" "+pattern);
 }
}