package com.dev.quikkkk.core.config;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OperationalReadinessHealthIndicatorTest {
 @Test void reportsUpWhenDependenciesAreHealthy(){
  var jdbc=mock(JdbcTemplate.class);
  when(jdbc.queryForObject("SELECT 1",Integer.class)).thenReturn(1);
  when(jdbc.queryForObject(contains("status IN"),eq(Integer.class))).thenReturn(3);
  when(jdbc.queryForObject(contains("status='FAILED'"),eq(Integer.class))).thenReturn(0);
  var health=new OperationalReadinessHealthIndicator(jdbc).health();
  assertThat(health.getStatus().getCode()).isEqualTo("UP");
 }
 @Test void reportsDegradedWhenOutboxBacklogIsTooLarge(){
  var jdbc=mock(JdbcTemplate.class);
  when(jdbc.queryForObject("SELECT 1",Integer.class)).thenReturn(1);
  when(jdbc.queryForObject(contains("status IN"),eq(Integer.class))).thenReturn(5001);
  when(jdbc.queryForObject(contains("status='FAILED'"),eq(Integer.class))).thenReturn(0);
  var health=new OperationalReadinessHealthIndicator(jdbc).health();
  assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
 }
 @Test void reportsDownWhenDatabaseCheckFails(){
  var jdbc=mock(JdbcTemplate.class);
  when(jdbc.queryForObject("SELECT 1",Integer.class)).thenThrow(new RuntimeException("db down"));
  var health=new OperationalReadinessHealthIndicator(jdbc).health();
  assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
 }
}