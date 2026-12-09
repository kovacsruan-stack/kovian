package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class BusinessUnitService {
 private final NamedParameterJdbcTemplate jdbc;
 public BusinessUnitService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public List<Map<String,Object>> list(UserPrincipal p){
  return jdbc.queryForList("SELECT * FROM business_units WHERE owner_user_id=:uid ORDER BY active DESC,name",Map.of("uid",p.id()));
 }
 @Transactional
 public Map<String,Object> create(UserPrincipal p,String name,String timezone){
  if(name==null||name.isBlank()||name.trim().length()>180)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  try{jdbc.update("INSERT INTO business_units(id,owner_user_id,name,timezone,active) VALUES(:id,:uid,:name,:tz,true)",
    new MapSqlParameterSource().addValue("id",id).addValue("uid",p.id()).addValue("name",name.trim()).addValue("tz",timezone==null||timezone.isBlank()?"America/Sao_Paulo":timezone.trim()));}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
  return one(id,p);
 }
 @Transactional
 public Map<String,Object> setActive(UserPrincipal p,String id,boolean active){
  if(!owns(id,p))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  if(!active && jdbc.queryForObject("SELECT COUNT(*) FROM business_units WHERE owner_user_id=:uid AND active=true",Map.of("uid",p.id()),Long.class)<=1)
   throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  jdbc.update("UPDATE business_units SET active=:active WHERE id=:id AND owner_user_id=:uid",Map.of("active",active,"id",id,"uid",p.id()));
  return one(id,p);
 }
 @Transactional(readOnly=true)
 public Map<String,Object> current(UserPrincipal p,String requestedId){
  if(requestedId!=null&&!requestedId.isBlank()&&owns(requestedId,p))return one(requestedId,p);
  List<Map<String,Object>> rows=jdbc.queryForList("SELECT * FROM business_units WHERE owner_user_id=:uid AND active=true ORDER BY created_date,id LIMIT 1",Map.of("uid",p.id()));
  if(rows.isEmpty())throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  return rows.get(0);
 }
 private boolean owns(String id,UserPrincipal p){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM business_units WHERE id=:id AND owner_user_id=:uid)",Map.of("id",id,"uid",p.id()),Boolean.class));}
 private Map<String,Object> one(String id,UserPrincipal p){try{return jdbc.queryForMap("SELECT * FROM business_units WHERE id=:id AND owner_user_id=:uid",Map.of("id",id,"uid",p.id()));}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
}
