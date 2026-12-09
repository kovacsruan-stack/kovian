package com.dev.quikkkk.modules.nutrition.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class NutritionMonitoringService {
 private final NamedParameterJdbcTemplate jdbc;
 public NutritionMonitoringService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public Map<String,Object> me(UserPrincipal p,int days){
  String client=clientId(p);
  return dashboard(client,clamp(days),false);
 }

 @Transactional(readOnly=true)
 public Map<String,Object> client(UserPrincipal p,String clientId,int days){
  authorizeTrainer(p,clientId);
  return dashboard(clientId,clamp(days),true);
 }

 private Map<String,Object> dashboard(String client,int days,boolean trainerView){
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("periodDays",days);
  out.put("plans",jdbc.queryForList("""
   SELECT id,plan_date,total_calories,target_calories,protein,carbs,fats,fiber,sugar,
          target_protein,target_carbs,target_fats,target_fiber,target_sugar,notes
   FROM meal_plans WHERE client_id=:client AND plan_date>=CURRENT_DATE-:days
   ORDER BY plan_date DESC,id DESC
   """,Map.of("client",client,"days",days)));
  out.put("mealAdherence",jdbc.queryForList("""
   SELECT mp.plan_date,COUNT(m.id) total_meals,
          COUNT(m.id) FILTER(WHERE m.completed) completed_meals,
          COALESCE(SUM(m.calories) FILTER(WHERE m.completed),0) completed_calories,
          COALESCE(MAX(mp.target_calories),0) target_calories
   FROM meal_plans mp LEFT JOIN meals m ON m.meal_plan_id=mp.id
   WHERE mp.client_id=:client AND mp.plan_date>=CURRENT_DATE-:days
   GROUP BY mp.plan_date ORDER BY mp.plan_date DESC
   """,Map.of("client",client,"days",days)));
  out.put("water",jdbc.queryForList("""
   SELECT intake_date,COALESCE(SUM(amount_ml),0) total_ml,COALESCE(MAX(target_ml),0) target_ml
   FROM water_intake WHERE client_id=:client AND intake_date>=CURRENT_DATE-:days
   GROUP BY intake_date ORDER BY intake_date DESC
   """,Map.of("client",client,"days",days)));
  Map<String,Object> totals=one("""
   SELECT COUNT(*) total_meals,COUNT(*) FILTER(WHERE completed) completed_meals,
          COALESCE(SUM(calories) FILTER(WHERE completed),0) completed_calories
   FROM meals m JOIN meal_plans mp ON mp.id=m.meal_plan_id
   WHERE mp.client_id=:client AND mp.plan_date>=CURRENT_DATE-:days
   """,Map.of("client",client,"days",days));
  long total=((Number)totals.get("total_meals")).longValue();
  long completed=((Number)totals.get("completed_meals")).longValue();
  out.put("adherencePercent",total==0?0:Math.round(completed*10000.0/total)/100.0);
  out.put("completedCalories",totals.get("completed_calories"));
  out.put("hydrationAverage",one("""
   SELECT COALESCE(AVG(day_total),0) average_ml FROM (
    SELECT intake_date,SUM(amount_ml) day_total FROM water_intake
    WHERE client_id=:client AND intake_date>=CURRENT_DATE-:days GROUP BY intake_date
   ) x
   """,Map.of("client",client,"days",days)).get("average_ml"));
  if(!trainerView){
   out.put("latestPlan",latestPlan(client));
  }
  return out;
 }

 private Map<String,Object> latestPlan(String client){
  return one("""
   SELECT id,plan_date,total_calories,target_calories,protein,carbs,fats,fiber,sugar,
          target_protein,target_carbs,target_fats,target_fiber,target_sugar,notes
   FROM meal_plans WHERE client_id=:client ORDER BY plan_date DESC,id DESC LIMIT 1
   """,Map.of("client",client));
 }

 private void authorizeTrainer(UserPrincipal p,String client){
  if(hasRole(p,"ADMIN"))return;
  if(!hasRole(p,"TRAINER"))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  Integer n=jdbc.queryForObject("""
   SELECT COUNT(*) FROM training_sessions ts
   JOIN attendances a ON a.session_id=ts.id
   JOIN trainer_profiles tp ON tp.id=ts.trainer_id
   WHERE a.client_id=:client AND tp.user_id=:uid AND ts.status NOT IN ('CANCELLED','CLOSED')
   """,Map.of("client",client,"uid",p.id()),Integer.class);
  if(n==null||n==0)throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
 }

 private boolean hasRole(UserPrincipal p,String role){
  return p.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_"+role));
 }
 private String clientId(UserPrincipal p){
  try{return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
 private int clamp(int d){return Math.min(Math.max(d,7),90);}
 private Map<String,Object> one(String sql,Map<String,Object> params){
  try{return jdbc.queryForMap(sql,params);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
