package com.dev.quikkkk.core.idempotency;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ApiIdempotencyServiceTest {
 @Test void firstClaimIsAcquired(){
  var jdbc=mock(NamedParameterJdbcTemplate.class);
  when(jdbc.update(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class))).thenReturn(1);
  var service=new ApiIdempotencyService(jdbc);
  assertThat(service.claim("key-12345","user:1","POST","/api/v1/test",Duration.ofHours(24)))
    .isEqualTo(ApiIdempotencyService.Claim.ACQUIRED);
 }
 @Test void completedExistingOperationIsRejectedAsCompleted(){
  var jdbc=mock(NamedParameterJdbcTemplate.class);
  when(jdbc.update(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class))).thenReturn(0);
  when(jdbc.query(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class),any(org.springframework.jdbc.core.RowMapper.class))).thenReturn(java.util.List.<String[]>of(new String[]{"POST","/api/v1/test","SUCCEEDED"}));
  var service=new ApiIdempotencyService(jdbc);
  assertThat(service.claim("key-12345","user:1","POST","/api/v1/test",Duration.ofHours(24)))
    .isEqualTo(ApiIdempotencyService.Claim.COMPLETED);
 }
 @Test void sameKeyOnDifferentOperationIsConflict(){
  var jdbc=mock(NamedParameterJdbcTemplate.class);
  when(jdbc.update(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class))).thenReturn(0);
  when(jdbc.query(anyString(),any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class),any(org.springframework.jdbc.core.RowMapper.class))).thenReturn(java.util.List.<String[]>of(new String[]{"POST","/api/v1/other","SUCCEEDED"}));
  var service=new ApiIdempotencyService(jdbc);
  assertThat(service.claim("key-12345","user:1","POST","/api/v1/test",Duration.ofHours(24)))
    .isEqualTo(ApiIdempotencyService.Claim.CONFLICT);
 }
}