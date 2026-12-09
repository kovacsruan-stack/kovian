package com.dev.quikkkk.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DistributedRateLimiterTest {
 @Test void localFallbackLimitsRequestsWhenRedisIsUnavailable(){
  ObjectProvider<StringRedisTemplate> provider=mock(ObjectProvider.class);
  when(provider.getIfAvailable()).thenReturn(null);
  DistributedRateLimiter limiter=new DistributedRateLimiter(provider);
  for(int i=0;i<20;i++) assertThat(limiter.tryAcquire("actor:client",20,Duration.ofMinutes(1))).isTrue();
  assertThat(limiter.tryAcquire("actor:client",20,Duration.ofMinutes(1))).isFalse();
 }
 @Test void keysAreIsolated(){
  ObjectProvider<StringRedisTemplate> provider=mock(ObjectProvider.class);
  when(provider.getIfAvailable()).thenReturn(null);
  DistributedRateLimiter limiter=new DistributedRateLimiter(provider);
  for(int i=0;i<20;i++) limiter.tryAcquire("a",20,Duration.ofMinutes(1));
  assertThat(limiter.tryAcquire("b",20,Duration.ofMinutes(1))).isTrue();
 }
}
