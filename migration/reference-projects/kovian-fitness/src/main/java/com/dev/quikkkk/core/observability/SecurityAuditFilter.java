package com.dev.quikkkk.core.observability;

import com.dev.quikkkk.core.utils.ClientIpUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.core.security.UserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

@Component
@ConditionalOnBean(NamedParameterJdbcTemplate.class)
@Order(Ordered.LOWEST_PRECEDENCE - 10)
public class SecurityAuditFilter extends OncePerRequestFilter {
 private final NamedParameterJdbcTemplate jdbc;
 public SecurityAuditFilter(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  try{chain.doFilter(req,res);}finally{
   int status=res.getStatus();
   if(req.getRequestURI().startsWith("/api/") && shouldAudit(req,status)) persist(req,status);
  }
 }
 private boolean shouldAudit(HttpServletRequest req,int status){
  if(status==401||status==403)return true;
  String m=req.getMethod(); if(!("POST".equals(m)||"PUT".equals(m)||"PATCH".equals(m)||"DELETE".equals(m)))return false;
  String p=req.getRequestURI();
  return p.contains("/auth/")||p.contains("/payment")||p.contains("/commercial/")||p.contains("/team/")||p.contains("/business-units")||p.contains("/admin/")||p.contains("/account-action/");
 }
 private void persist(HttpServletRequest req,int status){
  try{
   UserPrincipal user=SecurityUtils.currentUserOrNull();
   String path=req.getRequestURI(); if(path.length()>500)path=path.substring(0,500);
   String ua=req.getHeader("User-Agent"); if(ua!=null&&ua.length()>500)ua=ua.substring(0,500);
   jdbc.update("INSERT INTO security_audit_events(id,correlation_id,actor_user_id,actor_roles,event_type,http_method,request_path,response_status,client_ip,user_agent,success,detail) VALUES(:id,:cid,:actor,:roles,:event,:method,:path,:status,:ip,:ua,:success,:detail)",
    new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("cid",MDC.get(CorrelationIdFilter.MDC_KEY)).addValue("actor",user==null?null:user.id()).addValue("roles",user==null?null:String.join(",",user.roles())).addValue("event",status==401?"AUTH_UNAUTHORIZED":status==403?"AUTH_FORBIDDEN":"SENSITIVE_MUTATION").addValue("method",req.getMethod()).addValue("path",path).addValue("status",status).addValue("ip",ClientIpUtils.getClientIpAddress(req)).addValue("ua",ua).addValue("success",status<400).addValue("detail","request metadata only"));
  }catch(Exception ignored){}
 }
}
