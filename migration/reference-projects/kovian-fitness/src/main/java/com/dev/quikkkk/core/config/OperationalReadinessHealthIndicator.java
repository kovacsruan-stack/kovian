package com.dev.quikkkk.core.config;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component("operationalReadiness")
public class OperationalReadinessHealthIndicator implements HealthIndicator {
 private final JdbcTemplate jdbc;
 public OperationalReadinessHealthIndicator(JdbcTemplate jdbc){this.jdbc=jdbc;}
 @Override public Health health(){
  try{
   Integer one=jdbc.queryForObject("SELECT 1",Integer.class);
   Integer pending=jdbc.queryForObject("SELECT COUNT(*) FROM professional_event_outbox WHERE status IN ('PENDING','RETRY','PROCESSING') AND available_at<=CURRENT_TIMESTAMP",Integer.class);
   Integer failed=jdbc.queryForObject("SELECT COUNT(*) FROM professional_event_outbox WHERE status='FAILED'",Integer.class);
   long pendingValue=pending==null?0:pending, failedValue=failed==null?0:failed;
   Health.Builder b=Health.up().withDetail("database",one!=null&&one==1?"UP":"UNKNOWN").withDetail("outboxPending",pendingValue).withDetail("outboxFailed",failedValue);
   if(failedValue>1000||pendingValue>5000)return b.status("DEGRADED").build();
   return b.build();
  }catch(Exception e){return Health.down().withDetail("database","DOWN").withDetail("error","database readiness check failed").build();}
 }
}
