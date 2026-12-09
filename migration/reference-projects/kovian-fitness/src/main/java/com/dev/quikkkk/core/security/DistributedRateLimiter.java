package com.dev.quikkkk.core.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class DistributedRateLimiter {
 private static final int LOCAL_LIMIT=20;
 private static final long WINDOW_MS=60_000;
 private final StringRedisTemplate redis;
 private final ConcurrentHashMap<String,Window> local=new ConcurrentHashMap<>();
 public DistributedRateLimiter(org.springframework.beans.factory.ObjectProvider<StringRedisTemplate> provider){this.redis=provider.getIfAvailable();}
 public boolean tryAcquire(String key,int limit,Duration window){
  if(redis!=null){
   try{
    Long count=redis.opsForValue().increment("rate:"+key);
    if(count!=null&&count==1) redis.expire("rate:"+key,window);
    return count!=null&&count<=limit;
   }catch(Exception ignored){}
  }
  long now=System.currentTimeMillis(); Window current=local.compute(key,(k,v)->v==null||now-v.started>=window.toMillis()?new Window(now):v);
  return current.count.incrementAndGet()<=Math.min(limit,LOCAL_LIMIT);
 }
 private static final class Window{final long started;final AtomicInteger count=new AtomicInteger();Window(long started){this.started=started;}}
}
