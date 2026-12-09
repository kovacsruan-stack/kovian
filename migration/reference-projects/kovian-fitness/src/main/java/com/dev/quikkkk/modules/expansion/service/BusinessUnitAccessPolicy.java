package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class BusinessUnitAccessPolicy {
 private final NamedParameterJdbcTemplate jdbc; private final HttpServletRequest request; private final OpenFgaAuthorizationClient openFga;
 public BusinessUnitAccessPolicy(NamedParameterJdbcTemplate jdbc,HttpServletRequest request){this(jdbc,request,null);}
 @Autowired public BusinessUnitAccessPolicy(NamedParameterJdbcTemplate jdbc,HttpServletRequest request,OpenFgaAuthorizationClient openFga){this.jdbc=jdbc;this.request=request;this.openFga=openFga;}
 public String resolve(UserPrincipal p){
  String requested=request.getHeader("X-Business-Unit-Id");
  if(requested!=null&&!requested.isBlank()){
   if(!canAccess(requested,p)) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
   return requested;
  }
  try {
   return jdbc.queryForObject("SELECT id FROM business_units WHERE owner_user_id=:uid AND active=true ORDER BY created_date,id LIMIT 1",Map.of("uid",p.id()),String.class);
  } catch(Exception ignored) {
   try {
    return jdbc.queryForObject("SELECT business_unit_id FROM team_members WHERE user_id=:uid AND active=true AND business_unit_id IS NOT NULL ORDER BY business_unit_id LIMIT 1",Map.of("uid",p.id()),String.class);
   } catch(Exception e) {
    throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
   }
  }
 }
 public boolean owns(String id,UserPrincipal p){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM business_units WHERE id=:id AND owner_user_id=:uid AND active=true)",Map.of("id",id,"uid",p.id()),Boolean.class));}
 public boolean canAccess(String id,UserPrincipal p){
  if(p.roles().contains("ADMIN")) return true;
  if(openFga!=null){
   var externalDecision=openFga.checkBusinessUnitAccess(p,id);
   if(externalDecision.isPresent()) return externalDecision.get();
  }
  if(owns(id,p)) return true;
  return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM team_members tm WHERE tm.business_unit_id=:id AND tm.user_id=:uid AND tm.active=true)",Map.of("id",id,"uid",p.id()),Boolean.class));
 }
}
