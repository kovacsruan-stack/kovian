package com.dev.quikkkk.core.observability;

import org.slf4j.MDC;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class OperationalAuditService {
 private final NamedParameterJdbcTemplate jdbc;
 public OperationalAuditService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
 public void record(String component,String event,String status,long durationMs,String detail){
  try{
   String safe=detail==null?null:(detail.length()>2000?detail.substring(0,2000):detail);
   jdbc.update("INSERT INTO platform_operational_audit(id,correlation_id,component,event_type,status,duration_ms,detail) VALUES(:id,:cid,:component,:event,:status,:duration,:detail)",
    new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("cid",MDC.get(CorrelationIdFilter.MDC_KEY)).addValue("component",component).addValue("event",event).addValue("status",status).addValue("duration",durationMs).addValue("detail",safe));
  }catch(Exception ex){/* observability must never break the request path */}
 }
}
