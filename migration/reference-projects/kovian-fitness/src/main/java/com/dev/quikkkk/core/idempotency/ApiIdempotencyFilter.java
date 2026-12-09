package com.dev.quikkkk.core.idempotency;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;

@Component
@ConditionalOnBean(ApiIdempotencyService.class)
@Order(Ordered.LOWEST_PRECEDENCE - 20)
public class ApiIdempotencyFilter extends OncePerRequestFilter {
 public static final String HEADER="Idempotency-Key";
 private final ApiIdempotencyService service;
 public ApiIdempotencyFilter(ApiIdempotencyService service){this.service=service;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  if(!isMutation(req)||req.getHeader(HEADER)==null||req.getHeader(HEADER).isBlank()){chain.doFilter(req,res);return;}
  String key=req.getHeader(HEADER);
  if(key.length()>200||!key.matches("[A-Za-z0-9._:-]{8,200}")){res.sendError(400,"Invalid Idempotency-Key");return;}
  String actor=req.getUserPrincipal()==null?"anonymous:"+req.getRemoteAddr():"user:"+req.getUserPrincipal().getName();
  String authorization=req.getHeader("Authorization");
  if(authorization!=null&&!authorization.isBlank()) actor+=":auth-"+authorizationFingerprint(authorization);
  var claim=service.claim(key,actor,req.getMethod(),req.getRequestURI(),Duration.ofHours(24));
  if(claim==ApiIdempotencyService.Claim.COMPLETED){res.setStatus(409);res.setHeader("X-Idempotency-Status","COMPLETED");return;}
  if(claim==ApiIdempotencyService.Claim.CONFLICT){res.setStatus(409);res.setHeader("X-Idempotency-Status","CONFLICT");return;}
  try{chain.doFilter(req,res); if(res.getStatus()<500)service.complete(key,actor,res.getStatus()); else service.fail(key,actor);}
  catch(Exception ex){service.fail(key,actor);throw ex;}
 }
 private static String authorizationFingerprint(String authorization){try{return hex(MessageDigest.getInstance("SHA-256").digest(authorization.getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 unavailable",e);}}
 private static String hex(byte[] bytes){StringBuilder out=new StringBuilder(bytes.length*2);for(byte b:bytes)out.append(String.format("%02x",b));return out.toString();}
 private boolean isMutation(HttpServletRequest r){return switch(r.getMethod()){case "POST","PUT","PATCH","DELETE"->true;default->false;};}
}