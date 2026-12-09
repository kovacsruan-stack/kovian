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
public class RunningPerformanceService {
 private final NamedParameterJdbcTemplate jdbc;
 public RunningPerformanceService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public Map<String,Object> overview(UserPrincipal p){
  String client=clientId(p);
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("plans",jdbc.queryForList("""
   SELECT * FROM running_plans WHERE client_id=:client ORDER BY active DESC,created_date DESC,id DESC
   """,Map.of("client",client)));
  out.put("sessions",jdbc.queryForList("""
   SELECT rs.*,rp.name AS plan_name
   FROM running_sessions rs JOIN running_plans rp ON rp.id=rs.plan_id
   WHERE rp.client_id=:client ORDER BY rs.scheduled_date DESC NULLS LAST,rs.week_number DESC,rs.session_number DESC
   LIMIT 100
   """,Map.of("client",client)));
  out.put("integrations",jdbc.queryForList("""
   SELECT provider,external_account_id,enabled,last_synced_at,created_date FROM wearable_integrations WHERE user_id=:uid ORDER BY provider
   """,Map.of("uid",p.id())));
  out.put("metrics",jdbc.queryForList("""
   SELECT * FROM wearable_metrics WHERE user_id=:uid
   ORDER BY measured_at DESC,id DESC LIMIT 100
   """,Map.of("uid",p.id())));
  return out;
 }

 @Transactional
 public Map<String,Object> completeSession(UserPrincipal p,String sessionId,BigDecimal distance,Integer duration,Integer rpe,String notes){
  String client=clientId(p);
  Map<String,Object> session=one("""
   SELECT rs.*,rp.client_id FROM running_sessions rs JOIN running_plans rp ON rp.id=rs.plan_id
   WHERE rs.id=:id AND rp.client_id=:client FOR UPDATE
   """,Map.of("id",sessionId,"client",client));
  if(distance!=null&&distance.signum()<=0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  if(duration!=null&&duration<=0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  if(rpe!=null&&(rpe<1||rpe>10))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  jdbc.update("""
   UPDATE running_sessions SET distance_km=COALESCE(:distance,distance_km),
    duration_seconds=COALESCE(:duration,duration_seconds),rpe=COALESCE(:rpe,rpe),
    notes=COALESCE(:notes,notes),completed=true WHERE id=:id
   """,new MapSqlParameterSource().addValue("distance",distance).addValue("duration",duration)
    .addValue("rpe",rpe).addValue("notes",notes).addValue("id",sessionId));
  updateStreak(client);
  return one("SELECT * FROM running_sessions WHERE id=:id",Map.of("id",sessionId));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> performance(UserPrincipal p){
  String client=clientId(p);
  return jdbc.queryForList("""
   SELECT rp.id,rp.name,
          COUNT(rs.id) FILTER(WHERE rs.completed) completed_sessions,
          COALESCE(SUM(rs.distance_km) FILTER(WHERE rs.completed),0) total_distance_km,
          COALESCE(SUM(rs.duration_seconds) FILTER(WHERE rs.completed),0) total_duration_seconds,
          AVG(rs.rpe) FILTER(WHERE rs.completed) avg_rpe
   FROM running_plans rp LEFT JOIN running_sessions rs ON rs.plan_id=rp.id
   WHERE rp.client_id=:client GROUP BY rp.id,rp.name ORDER BY rp.created_date DESC
   """,Map.of("client",client));
 }

 private void updateStreak(String client){
  jdbc.update("""
   INSERT INTO client_streaks(id,client_id,current_streak,best_streak,last_activity_date)
   VALUES(:id,:client,1,1,CURRENT_DATE)
   ON CONFLICT(client_id) DO UPDATE SET
    current_streak=CASE WHEN client_streaks.last_activity_date=CURRENT_DATE THEN client_streaks.current_streak
      WHEN client_streaks.last_activity_date=CURRENT_DATE-1 THEN client_streaks.current_streak+1 ELSE 1 END,
    best_streak=GREATEST(client_streaks.best_streak,
      CASE WHEN client_streaks.last_activity_date=CURRENT_DATE THEN client_streaks.current_streak
       WHEN client_streaks.last_activity_date=CURRENT_DATE-1 THEN client_streaks.current_streak+1 ELSE 1 END),
    last_activity_date=CURRENT_DATE
   """,Map.of("id",UUID.randomUUID().toString(),"client",client));
 }
 private String clientId(UserPrincipal p){
  try{return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
 private Map<String,Object> one(String sql,Map<String,Object> p){
  try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
