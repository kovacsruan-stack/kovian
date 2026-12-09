package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class OperationsCommandCenterService {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy unitPolicy;
 public OperationsCommandCenterService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional(readOnly=true)
 public Map<String,Object> trainerHome(UserPrincipal p){
  if(p.roles()==null||(!p.roles().contains("TRAINER")&&!p.roles().contains("ADMIN"))) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  String unit=unitPolicy.resolve(p);
  String trainer=trainerId(p,unit);
  MapSqlParameterSource q=new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit);
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("today",jdbc.queryForMap("""
    SELECT COUNT(*) FILTER(WHERE status='SCHEDULED') scheduled,
           COUNT(*) FILTER(WHERE status='COMPLETED') completed,
           COUNT(*) FILTER(WHERE status='CANCELLED') cancelled
    FROM training_sessions WHERE trainer_id=:trainer AND start_time::date=CURRENT_DATE
    """,q));
  out.put("students",jdbc.queryForMap("""
    SELECT COUNT(*) FILTER(WHERE active=true) active,
           COUNT(*) FILTER(WHERE active=false) inactive
    FROM client_profiles WHERE id IN (SELECT client_id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)
    """,q));
  out.put("attention",jdbc.queryForList("""
    SELECT id,client_id,alert_type,severity,score,reason,created_date
    FROM retention_alerts WHERE trainer_id=:trainer AND resolved=false
    ORDER BY CASE severity WHEN 'CRITICAL' THEN 4 WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END DESC,score DESC NULLS LAST,created_date DESC LIMIT 20
    """,q));
  out.put("expiringMemberships",jdbc.queryForList("""
    SELECT m.id,m.client_id,m.end_date,c.first_name,c.last_name
    FROM memberships m JOIN client_profiles c ON c.id=m.client_id
    WHERE m.trainer_id=:trainer AND m.business_unit_id=:unit AND m.status='ACTIVE'
      AND m.end_date BETWEEN CURRENT_DATE AND CURRENT_DATE+INTERVAL '14 days'
    ORDER BY m.end_date,m.id LIMIT 20
    """,q));
  out.put("expiringPrograms",jdbc.queryForList("""
    SELECT cwp.id,cwp.client_id,cwp.end_date,c.first_name,c.last_name
    FROM client_workout_plans cwp JOIN client_profiles c ON c.id=cwp.client_id
    WHERE cwp.trainer_id=:trainer AND cwp.status='ACTIVE'
      AND cwp.end_date BETWEEN CURRENT_DATE AND CURRENT_DATE+INTERVAL '14 days'
    ORDER BY cwp.end_date,cwp.id LIMIT 20
    """,q));
  out.put("overduePayments",jdbc.queryForList("""
    SELECT p.id,p.membership_id,p.amount,p.due_date,p.client_id,c.first_name,c.last_name
    FROM payments p JOIN client_profiles c ON c.id=p.client_id
    WHERE p.payment_status='PENDING' AND p.due_date<CURRENT_DATE
      AND p.client_id IN (SELECT client_id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)
    ORDER BY p.due_date,p.id LIMIT 20
    """,q));
  out.put("finance",jdbc.queryForMap("""
    SELECT
      COALESCE((SELECT SUM(amount) FROM payments p WHERE p.status='PAID' AND p.paid_at::date=CURRENT_DATE AND p.membership_id IN (SELECT id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)),0) revenue_today,
      COALESCE((SELECT SUM(amount) FROM business_expenses e WHERE e.status='PAID' AND e.paid_at::date=CURRENT_DATE AND e.trainer_id=:trainer AND e.business_unit_id=:unit),0) expenses_today,
      COALESCE((SELECT SUM(amount) FROM business_expenses e WHERE e.status='PENDING' AND e.trainer_id=:trainer AND e.business_unit_id=:unit),0) pending_expenses
    """,q));
  out.put("actions",actionSummary(out));
  return out;
 }

 private Map<String,Object> actionSummary(Map<String,Object> out){
  int alerts=((List<?>)out.get("attention")).size();
  int memberships=((List<?>)out.get("expiringMemberships")).size();
  int programs=((List<?>)out.get("expiringPrograms")).size();
  int overdue=((List<?>)out.get("overduePayments")).size();
  return Map.of("total",alerts+memberships+programs+overdue,"retentionAlerts",alerts,"membershipRenewals",memberships,"programRenewals",programs,"overduePayments",overdue);
 }

 private String trainerId(UserPrincipal p,String unit){
  try{return jdbc.queryForObject("""
    SELECT COALESCE(
      (SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true LIMIT 1),
      (SELECT owner_trainer_id FROM team_members WHERE user_id=:uid AND business_unit_id=:unit AND active=true LIMIT 1)
    )
    """,new MapSqlParameterSource().addValue("uid",p.id()).addValue("unit",unit),String.class);}
  catch(Exception e){throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
