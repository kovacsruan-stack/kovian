package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.IDN;
import java.util.*;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class CustomDomainService {
 private static final Pattern HOST=Pattern.compile("^(?=.{1,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$");
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy access;
 private final BrandEntitlementService entitlements;

 @Transactional(readOnly=true)
 public Map<String,Object> current(UserPrincipal p){
  String unit=access.resolve(p);
  return jdbc.query("SELECT id,hostname,status,verification_token verificationToken,verified_at verifiedAt,ssl_status sslStatus FROM custom_domains WHERE business_unit_id=:unit",Map.of("unit",unit),rs->rs.next()?map(rs):Map.of());
 }

 @Transactional
 public Map<String,Object> save(UserPrincipal p,String hostname){
  if(!entitlements.allows(p,"canUseCustomDomain")) throw new IllegalStateException("Seu plano nÃ£o inclui domÃ­nio personalizado.");
  String normalized=normalize(hostname);
  if(normalized==null) throw new IllegalArgumentException("Informe um domÃ­nio vÃ¡lido.");
  String unit=access.resolve(p);
  String token=UUID.randomUUID().toString().replace("-","");
  jdbc.update("""
   INSERT INTO custom_domains(id,business_unit_id,hostname,status,verification_token,ssl_status)
   VALUES(:id,:unit,:host,'PENDING',:token,'PENDING')
   ON CONFLICT(business_unit_id) DO UPDATE SET hostname=:host,status='PENDING',verification_token=:token,verified_at=NULL,ssl_status='PENDING'
  """,new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("unit",unit).addValue("host",normalized).addValue("token",token));
  return current(p);
 }

 private Map<String,Object> map(java.sql.ResultSet rs)throws java.sql.SQLException{
  Map<String,Object> out=new LinkedHashMap<>();out.put("id",rs.getString("id"));out.put("hostname",rs.getString("hostname"));out.put("status",rs.getString("status"));out.put("verificationToken",rs.getString("verificationToken"));out.put("verifiedAt",rs.getTimestamp("verifiedAt")==null?null:rs.getTimestamp("verifiedAt").toString());out.put("sslStatus",rs.getString("sslStatus"));return out;
 }
 private static String normalize(String value){
  if(value==null||value.isBlank())return null;
  String host=IDN.toASCII(value.trim().toLowerCase(Locale.ROOT).replaceFirst("^https?://","").replaceAll("/.*$",""));
  return HOST.matcher(host).matches()?host:null;
 }
}
