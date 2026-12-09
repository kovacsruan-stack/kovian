package com.dev.quikkkk.core.observability;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.slf4j.MDC;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OperationalAuditServiceTest {
 private final NamedParameterJdbcTemplate jdbc=mock(NamedParameterJdbcTemplate.class);
 private final OperationalAuditService service=new OperationalAuditService(jdbc);
 @AfterEach void clear(){MDC.clear();}
 @Test void auditFailureNeverEscapesToBusinessPath(){
  when(jdbc.update(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class))).thenThrow(new RuntimeException("db unavailable"));
  assertThatCode(() -> service.record("HTTP","REQUEST_DEGRADED","ERROR",1200,"GET /api/test")).doesNotThrowAnyException();
 }
 @Test void auditPersistsBoundedDetailAndCorrelationId(){
  MDC.put(CorrelationIdFilter.MDC_KEY,"corr-12345");
  service.record("HTTP","REQUEST_DEGRADED","SLOW",1200,"x".repeat(3000));
  verify(jdbc).update(eq("INSERT INTO platform_operational_audit(id,correlation_id,component,event_type,status,duration_ms,detail) VALUES(:id,:cid,:component,:event,:status,:duration,:detail)"),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class));
 }
}
