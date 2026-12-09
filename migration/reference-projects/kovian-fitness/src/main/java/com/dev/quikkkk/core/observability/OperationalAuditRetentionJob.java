package com.dev.quikkkk.core.observability;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OperationalAuditRetentionJob {
 private final JdbcTemplate jdbc;
 private final int retentionDays;
 public OperationalAuditRetentionJob(JdbcTemplate jdbc,@Value("${app.observability.audit-retention-days:90}") int retentionDays){
  this.jdbc=jdbc;this.retentionDays=Math.max(7,Math.min(retentionDays,3650));
 }
 @Scheduled(cron="${app.observability.audit-retention-cron:0 20 3 * * *}")
 public void purge(){
  jdbc.update("DELETE FROM security_audit_events WHERE created_date < CURRENT_TIMESTAMP - (? * INTERVAL '1 day')",retentionDays);
  jdbc.update("DELETE FROM platform_operational_audit WHERE created_date < CURRENT_TIMESTAMP - (? * INTERVAL '1 day')",retentionDays);
 }
}