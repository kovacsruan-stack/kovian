package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class TeamManagementService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy unitPolicy;
 public TeamManagementService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional(readOnly=true)
 public Map<String,Object> overview(UserPrincipal p){
   String owner=ownerTrainer(p); String unit=unitPolicy.resolve(p);
   Map<String,Object> out=new LinkedHashMap<>();
   out.put("roles",jdbc.queryForList("""
     SELECT r.*,COUNT(m.id) AS member_count
     FROM team_roles_permissions r LEFT JOIN team_members m ON m.role_id=r.id AND m.active=true
     WHERE r.trainer_id=:owner GROUP BY r.id ORDER BY r.role_name
     """,new MapSqlParameterSource().addValue("owner",owner).addValue("unit",unit)));
   out.put("members",jdbc.queryForList("""
     SELECT m.*,u.contact_email,r.role_name
     FROM team_members m JOIN users u ON u.id=m.user_id
     LEFT JOIN team_roles_permissions r ON r.id=m.role_id
     WHERE m.owner_trainer_id=:owner AND m.business_unit_id=:unit ORDER BY m.active DESC,m.created_date
     """,Map.of("owner",owner,"unit",unit)));
   out.put("commissions",jdbc.queryForList("""
     SELECT tm.id AS member_id,u.contact_email,tm.commission_rate,
            COALESCE(SUM(c.amount),0) AS accrued_amount,
            COALESCE(SUM(CASE WHEN c.status='PAID' THEN c.amount ELSE 0 END),0) AS paid_amount
     FROM team_members tm JOIN users u ON u.id=tm.user_id
     LEFT JOIN team_commission_entries c ON c.team_member_id=tm.id
     WHERE tm.owner_trainer_id=:owner AND tm.business_unit_id=:unit
     GROUP BY tm.id,u.contact_email,tm.commission_rate
     ORDER BY accrued_amount DESC
     """,Map.of("owner",owner)));
   return out;
 }

 @Transactional
 public Map<String,Object> createRole(UserPrincipal p,String name,Map<String,Object> permissions){
   String owner=ownerTrainer(p); validateName(name);
   String id=UUID.randomUUID().toString();
   try {
    jdbc.update("""
      INSERT INTO team_roles_permissions(id,trainer_id,role_name,permissions)
      VALUES(:id,:owner,:name,CAST(:permissions AS jsonb))
      """,new MapSqlParameterSource().addValue("id",id).addValue("owner",owner).addValue("name",name.trim()).addValue("permissions",toJson(permissions)));
   } catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
   audit(p,"ROLE_CREATED","ROLE",id,Map.of("roleName",name.trim())); return one("SELECT * FROM team_roles_permissions WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public Map<String,Object> addMember(UserPrincipal p,String userId,String roleId,BigDecimal rate){
   String owner=ownerTrainer(p); String unit=unitPolicy.resolve(p);
   if(rate!=null&&(rate.signum()<0||rate.compareTo(BigDecimal.valueOf(100))>0))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
   ensureUser(userId);
   if(roleId!=null) one("SELECT id FROM team_roles_permissions WHERE id=:role AND trainer_id=:owner",Map.of("role",roleId,"owner",owner));
   String id=UUID.randomUUID().toString();
   try{
    jdbc.update("""
      INSERT INTO team_members(id,owner_trainer_id,user_id,role_id,commission_rate,business_unit_id)
      VALUES(:id,:owner,:user,:role,:rate,:unit)
      """,new MapSqlParameterSource().addValue("id",id).addValue("owner",owner).addValue("user",userId).addValue("role",roleId).addValue("rate",rate).addValue("unit",unit));
   }catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
   audit(p,"MEMBER_ADDED","TEAM_MEMBER",id,Map.of("userId",userId)); return one("SELECT * FROM team_members WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public Map<String,Object> setMemberRole(UserPrincipal p,String memberId,String roleId){
   String owner=ownerTrainer(p);
   one("SELECT id FROM team_members WHERE id=:member AND owner_trainer_id=:owner",Map.of("member",memberId,"owner",owner));
   if(roleId!=null)one("SELECT id FROM team_roles_permissions WHERE id=:role AND trainer_id=:owner",Map.of("role",roleId,"owner",owner));
   jdbc.update("UPDATE team_members SET role_id=:role WHERE id=:member AND owner_trainer_id=:owner",Map.of("role",roleId,"member",memberId,"owner",owner));
   audit(p,"MEMBER_ROLE_CHANGED","TEAM_MEMBER",memberId,Map.of("roleId",roleId==null?"":roleId)); return one("SELECT * FROM team_members WHERE id=:member",Map.of("member",memberId));
 }

 @Transactional
 public Map<String,Object> recordCommission(UserPrincipal p,String memberId,BigDecimal baseAmount,String sourceType,String sourceId){
   String owner=ownerTrainer(p);
   Map<String,Object> member=one("""
      SELECT id,commission_rate FROM team_members
      WHERE id=:member AND owner_trainer_id=:owner AND active=true FOR UPDATE
      """,Map.of("member",memberId,"owner",owner));
   if(baseAmount==null||baseAmount.signum()<0||sourceType==null||sourceType.isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
   BigDecimal rate=(BigDecimal)member.get("commission_rate");
   BigDecimal amount=rate==null?BigDecimal.ZERO:baseAmount.multiply(rate).divide(BigDecimal.valueOf(100));
   String id=UUID.randomUUID().toString();
   try{
    jdbc.update("""
      INSERT INTO team_commission_entries(id,team_member_id,base_amount,rate,amount,source_type,source_id,status)
      VALUES(:id,:member,:base,:rate,:amount,:type,:source,'ACCRUED')
      """,new MapSqlParameterSource().addValue("id",id).addValue("member",memberId).addValue("base",baseAmount).addValue("rate",rate).addValue("amount",amount).addValue("type",sourceType.trim()).addValue("source",sourceId));
   }catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
   audit(p,"COMMISSION_ACCRUED","COMMISSION",id,Map.of("memberId",memberId,"sourceType",sourceType)); return one("SELECT * FROM team_commission_entries WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public Map<String,Object> payCommission(UserPrincipal p,String entryId){
   String owner=ownerTrainer(p); String unit=unitPolicy.resolve(p);
   int n=jdbc.update("""
    UPDATE team_commission_entries c SET status='PAID',paid_at=CURRENT_TIMESTAMP
    FROM team_members m
    WHERE c.id=:id AND c.team_member_id=m.id AND m.owner_trainer_id=:owner
      AND m.business_unit_id=:unit AND c.status='ACCRUED'
    """,Map.of("id",entryId,"owner",owner,"unit",unit));
   if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
   audit(p,"COMMISSION_PAID","COMMISSION",entryId,Map.of()); return one("SELECT * FROM team_commission_entries WHERE id=:id",Map.of("id",entryId));
 }

 @Transactional(readOnly=true)
 public Map<String,Object> pendingCommissions(UserPrincipal p){
   String owner=ownerTrainer(p); String unit=unitPolicy.resolve(p);
   return Map.of("entries",jdbc.queryForList("SELECT c.*,m.user_id FROM team_commission_entries c JOIN team_members m ON m.id=c.team_member_id WHERE m.owner_trainer_id=:owner AND m.business_unit_id=:unit AND m.active=true AND c.status='ACCRUED' ORDER BY c.created_date DESC,c.id DESC",Map.of("owner",owner,"unit",unit)));
 }
 public Map<String,Object> currentPermission(UserPrincipal p,String permission){
   if(permission==null||permission.isBlank()||permission.length()>100)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST); 
   Map<String,Object> result=one("""
    SELECT r.id AS role_id,r.role_name,\n           (COALESCE(r.permissions ->> :permission,'false')='true') AS allowed\n    FROM team_members m JOIN team_roles_permissions r ON r.id=m.role_id\n    WHERE m.user_id=:uid AND m.business_unit_id=:unit AND m.active=true\n      AND team_permissions_are_boolean(r.permissions)\n    ORDER BY allowed DESC,r.id LIMIT 1\n    """,new MapSqlParameterSource().addValue("uid",p.id()).addValue("unit",unitPolicy.resolve(p)).addValue("permission",permission.trim()));
   return result;
 }

 private String ownerTrainer(UserPrincipal p){
  if(p.roles().contains("ADMIN")){ throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST); }
  try{return jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
 private void ensureUser(String id){one("SELECT id FROM users WHERE id=:id AND enabled=true",Map.of("id",id));}
 private void validateName(String n){if(n==null||n.isBlank()||n.length()>80)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
 private String toJson(Map<String,Object> m){
  if(m==null||m.isEmpty())return "{}";
  try{return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(m);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
 }
 private void audit(UserPrincipal p,String action,String type,String id,Map<String,Object> details){try{String unit=unitPolicy.resolve(p);String json=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(details);jdbc.update("INSERT INTO team_admin_audit(id,business_unit_id,actor_user_id,action,resource_type,resource_id,details) VALUES(:id,:unit,:actor,:action,:type,:resource,CAST(:details AS jsonb))",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("unit",unit).addValue("actor",p.id()).addValue("action",action).addValue("type",type).addValue("resource",id).addValue("details",json));}catch(Exception ignored){}}
 private Map<String,Object> one(String sql,org.springframework.jdbc.core.namedparam.SqlParameterSource p){ try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);} }
 private Map<String,Object> one(String sql,Map<String,Object> p){
  try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
