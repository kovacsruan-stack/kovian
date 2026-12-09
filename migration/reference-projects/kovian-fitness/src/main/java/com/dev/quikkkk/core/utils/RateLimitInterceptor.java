package com.dev.quikkkk.core.utils;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.DistributedRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.servlet.HandlerInterceptor;
import java.time.Duration;
import static com.dev.quikkkk.core.enums.ErrorCode.TOO_MANY_REQUESTS;

@Component
@ConditionalOnBean(DistributedRateLimiter.class)
public class RateLimitInterceptor implements HandlerInterceptor {
 private final DistributedRateLimiter limiter;
 public RateLimitInterceptor(DistributedRateLimiter limiter){this.limiter=limiter;}
 @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler){
  String identifier=SecurityUtils.getCurrentUserIdOrNull();
  if(identifier==null)identifier=ClientIpUtils.getClientIpAddress(request);
  String path=request.getRequestURI();
  int limit=path.startsWith("/api/v1/auth/")?12:(path.startsWith("/api/v1/commercial/public/")?60:120);
  String bucket=(identifier.length()>180?identifier.substring(0,180):identifier)+":"+request.getMethod()+":"+normalize(path);
  if(!limiter.tryAcquire("http:"+bucket,limit,Duration.ofMinutes(1))){
   response.setHeader("Retry-After","60");
   throw new BusinessException(TOO_MANY_REQUESTS);
  }
  return true;
 }
 private String normalize(String path){
  if(path==null||path.isBlank())return "/";
  String p=path.replaceAll("/[0-9a-fA-F]{8,}(/|$)","/id$1");
  return p.length()>180?p.substring(0,180):p;
 }
}