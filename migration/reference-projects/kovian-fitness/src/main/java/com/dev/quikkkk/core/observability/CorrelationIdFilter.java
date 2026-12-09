package com.dev.quikkkk.core.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {
 public static final String HEADER="X-Correlation-Id";
 public static final String MDC_KEY="correlationId";
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
  String incoming=request.getHeader(HEADER); if(incoming==null||incoming.isBlank()) incoming=request.getHeader("X-Request-ID");
  String id=incoming!=null&&incoming.matches("[A-Za-z0-9._:-]{8,100}")?incoming:UUID.randomUUID().toString();
  MDC.put(MDC_KEY,id); response.setHeader(HEADER,id); response.setHeader("X-Request-ID",id); response.setHeader("Cache-Control","no-store"); response.setHeader("Pragma","no-cache");
  try{chain.doFilter(request,response);}finally{MDC.remove(MDC_KEY);}
 }
}
