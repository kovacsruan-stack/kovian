package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandEntitlementService {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy access;

 @Transactional
 public Map<String,Object> current(UserPrincipal p){
  String unit=access.resolve(p);
  ensure(unit);
  return read(unit);
 }

 @Transactional
 public Map<String,Object> assign(UserPrincipal p,String businessUnitId,String planCode,String status){
  if(!p.roles().contains("ADMIN")) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  if(!access.canAccess(businessUnitId,p)) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  String code=normalize(planCode);
  Map<String,Object> plan=jdbc.queryForMap("SELECT * FROM brand_commercial_plans WHERE code=:code AND active=true",Map.of("code",code));
  String normalizedStatus=normalize(status)==null?"ACTIVE":status.trim().toUpperCase(Locale.ROOT);
  if(!Set.of("TRIAL","ACTIVE","PAST_DUE","CANCELLED").contains(normalizedStatus)) throw new IllegalArgumentException("Status de assinatura inválido.");
  jdbc.update("INSERT INTO business_unit_brand_subscriptions(id,business_unit_id,plan_code,status,admin_override) VALUES(:id,:unit,:plan,:status,true) ON CONFLICT(business_unit_id) DO UPDATE SET plan_code=:plan,status=:status,admin_override=true",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("unit",businessUnitId).addValue("plan",plan.get("code")).addValue("status",normalizedStatus));
  return read(businessUnitId);
 }

 public boolean allows(UserPrincipal p,String capability){
  String unit=access.resolve(p);
  ensure(unit);
  Map<String,Object> r=read(unit);
  boolean active=Set.of("TRIAL","ACTIVE").contains(String.valueOf(r.get("status")));
  return active && Boolean.TRUE.equals(r.get(capability));
 }

 private void ensure(String unit){
  jdbc.update("INSERT INTO business_unit_brand_subscriptions(id,business_unit_id,plan_code,status) VALUES(:id,:unit,'ESSENTIAL','ACTIVE') ON CONFLICT(business_unit_id) DO NOTHING",Map.of("id",UUID.randomUUID().toString(),"unit",unit));
 }
 private Map<String,Object> read(String unit){
  return jdbc.queryForMap("""
   SELECT s.business_unit_id businessUnitId,s.plan_code planCode,p.name planName,s.status,
          p.can_customize_colors canCustomizeColors,p.can_customize_logo canCustomizeLogo,
          p.can_customize_icon canCustomizeIcon,p.can_customize_cover canCustomizeCover,
          p.can_customize_font canCustomizeFont,p.can_use_ai canUseAi,p.can_rollback canRollback,
          p.can_remove_platform_branding canRemovePlatformBranding,p.can_use_custom_domain canUseCustomDomain,
          p.can_publish_public_profile canPublishPublicProfile,
          s.current_period_start currentPeriodStart,s.current_period_end currentPeriodEnd,s.admin_override adminOverride
   FROM business_unit_brand_subscriptions s JOIN brand_commercial_plans p ON p.code=s.plan_code
   WHERE s.business_unit_id=:unit
  """,Map.of("unit",unit));
 }
 private static String normalize(String v){return v==null||v.isBlank()?null:v.trim().toUpperCase(Locale.ROOT);}
}
