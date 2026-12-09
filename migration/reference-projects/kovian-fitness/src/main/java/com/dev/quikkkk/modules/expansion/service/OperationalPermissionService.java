package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class OperationalPermissionService {
 private final NamedParameterJdbcTemplate jdbc; private final TeamScaleOperationsService scaleOperations; private final BusinessUnitAccessPolicy unitPolicy;
 public OperationalPermissionService(NamedParameterJdbcTemplate jdbc,TeamScaleOperationsService scaleOperations,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.scaleOperations=scaleOperations;this.unitPolicy=unitPolicy;}

 public boolean hasPermission(UserPrincipal p,String permission){
  if(p==null)return false;
  if(p.roles().contains("ADMIN"))return true;
  if(permission==null||permission.isBlank())return false;
  String safePermission=permission.trim();
  String unit;
  try { unit = unitPolicy.resolve(p); } catch(Exception e) { return false; }
  if(scaleOperations.hasDelegatedPermission(p,safePermission)) return true;
  try{
   Boolean allowed=jdbc.queryForObject("""
    SELECT EXISTS(
      SELECT 1 FROM team_members m
      JOIN team_roles_permissions r ON r.id=m.role_id
      WHERE m.user_id=:uid AND m.business_unit_id=:unit AND m.active=true
        AND COALESCE((r.permissions ->> :permission)::boolean,false)=true
    )
    """,Map.of("uid",p.id(),"unit",unit,"permission",safePermission),Boolean.class);
   return Boolean.TRUE.equals(allowed);
  }catch(Exception e){return false;}
 }

 public void require(UserPrincipal p,String permission){
  if(!hasPermission(p,permission))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
 }
}
