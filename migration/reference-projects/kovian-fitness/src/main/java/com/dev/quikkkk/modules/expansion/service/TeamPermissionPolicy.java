package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component("teamPermissionPolicy")
public class TeamPermissionPolicy {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy unitPolicy; private final TeamScaleOperationsService scaleOperations;

 public TeamPermissionPolicy(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy,TeamScaleOperationsService scaleOperations){
  this.jdbc=jdbc; this.unitPolicy=unitPolicy; this.scaleOperations=scaleOperations;
 }

 public boolean has(UserPrincipal p,String permission){
  if(p==null||permission==null||permission.isBlank()||permission.length()>100) return false;
  String safePermission=permission.trim();
  String unit;
  try { unit=unitPolicy.resolve(p); } catch(Exception e) { return false; }
  if(scaleOperations.hasDelegatedPermission(p,safePermission)) return true;
  if(p.roles().contains("ADMIN")) return true;
  boolean owner=Boolean.TRUE.equals(jdbc.queryForObject("""
    SELECT EXISTS(SELECT 1 FROM business_units WHERE id=:unit AND owner_user_id=:uid AND active=true)
    """,Map.of("unit",unit,"uid",p.id()),Boolean.class));
  if(owner)return true;
  return Boolean.TRUE.equals(jdbc.queryForObject("""
   SELECT EXISTS(
    SELECT 1
    FROM team_members m
    JOIN team_roles_permissions r ON r.id=m.role_id
    WHERE m.user_id=:uid AND m.business_unit_id=:unit AND m.active=true
      AND team_permissions_are_boolean(r.permissions)
      AND COALESCE(r.permissions ->> :permission,'false')='true'
   )
   """,new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
      .addValue("uid",p.id()).addValue("unit",unit).addValue("permission",safePermission),Boolean.class));
 }
}
