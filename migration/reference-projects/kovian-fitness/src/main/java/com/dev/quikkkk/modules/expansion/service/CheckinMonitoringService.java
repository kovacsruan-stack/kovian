package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
public class CheckinMonitoringService {
 private final NamedParameterJdbcTemplate jdbc;
 public CheckinMonitoringService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional
 public Map<String,Object> submit(UserPrincipal p,Integer mood,Integer energy,Integer sleep,Integer soreness,Integer stress,String notes){
  String client=clientId(p);
  validate(mood);validate(energy);validate(sleep);validate(soreness);validate(stress);
  LocalDate today=LocalDate.now();
  String id=UUID.randomUUID().toString();
  try{
   jdbc.update("""
    INSERT INTO client_checkins(id,client_id,trainer_id,mood,energy,sleep_quality,soreness,stress,notes,checkin_date)
    VALUES(:id,:client,(SELECT trainer_id FROM training_sessions ts JOIN training_client tc ON tc.training_id=ts.id WHERE tc.client_id=:client ORDER BY ts.start_time DESC LIMIT 1),:mood,:energy,:sleep,:soreness,:stress,:notes,:date)
    ON CONFLICT (client_id,checkin_date) DO UPDATE SET mood=EXCLUDED.mood,energy=EXCLUDED.energy,sleep_quality=EXCLUDED.sleep_quality,soreness=EXCLUDED.soreness,stress=EXCLUDED.stress,notes=EXCLUDED.notes
    """,new MapSqlParameterSource().addValue("id",id).addValue("client",client).addValue("mood",mood).addValue("energy",energy).addValue("sleep",sleep).addValue("soreness",soreness).addValue("stress",stress).addValue("notes",notes).addValue("date",today));
  }catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
  refreshRetention(client);
  awardCheckinPoints(client,id);
  return one("SELECT * FROM client_checkins WHERE client_id=:client AND checkin_date=:date",Map.of("client",client,"date",today));
 }

 @Transactional(readOnly=true)
 public Map<String,Object> dashboard(UserPrincipal p,int days){
  String client=clientId(p); int safe=Math.min(Math.max(days,7),90);
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("checkins",jdbc.queryForList("""
   SELECT * FROM client_checkins WHERE client_id=:client AND checkin_date>=CURRENT_DATE-:days
   ORDER BY checkin_date DESC
   """,Map.of("client",client,"days",safe)));
  out.put("alerts",jdbc.queryForList("""
   SELECT * FROM retention_alerts WHERE client_id=:client AND resolved=false ORDER BY severity DESC,score DESC NULLS LAST,created_date DESC
   """,Map.of("client",client)));
  out.put("streak",one("SELECT * FROM client_streaks WHERE client_id=:client",Map.of("client",client)));
  return out;
 }

 @Transactional
 public Map<String,Object> resolveAlert(UserPrincipal p,String alertId){
  String client=clientId(p);
  int n=jdbc.update("UPDATE retention_alerts SET resolved=true,resolved_at=CURRENT_TIMESTAMP WHERE id=:id AND client_id=:client AND resolved=false",Map.of("id",alertId,"client",client));
  if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  return one("SELECT * FROM retention_alerts WHERE id=:id",Map.of("id",alertId));
 }


 private void awardCheckinPoints(String client,String checkinId){
  jdbc.update("""
   INSERT INTO gamification_accounts(id,client_id,points,level,current_streak_days,best_streak_days)
   VALUES(:id,:client,0,1,0,0) ON CONFLICT(client_id) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"client",client));
  Map<String,Object> acc=one("SELECT id FROM gamification_accounts WHERE client_id=:client FOR UPDATE",Map.of("client",client));
  jdbc.update("""
   INSERT INTO gamification_events(id,account_id,event_type,source_key,points)
   VALUES(:id,:account,'CHECKIN','CHECKIN:'||:checkin,5)
   ON CONFLICT(account_id,event_type,source_key) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"account",acc.get("id"),"checkin",checkinId));
  jdbc.update("""
   UPDATE gamification_accounts SET points=(SELECT COALESCE(SUM(points),0) FROM gamification_events WHERE account_id=:id),
    level=GREATEST(1,FLOOR((SELECT COALESCE(SUM(points),0) FROM gamification_events WHERE account_id=:id)/100)+1)
   WHERE id=:id
   """,Map.of("id",acc.get("id")));
 }

 private void refreshRetention(String client){
  Map<String,Object> c=one("SELECT COALESCE(AVG(energy),3) energy,COALESCE(AVG(sleep_quality),3) sleep,COALESCE(AVG(stress),3) stress,COALESCE(AVG(soreness),3) soreness FROM client_checkins WHERE client_id=:client AND checkin_date>=CURRENT_DATE-6",Map.of("client",client));
  double risk=(3-((Number)c.get("energy")).doubleValue())*20+(3-((Number)c.get("sleep")).doubleValue())*15+(((Number)c.get("stress")).doubleValue()-3)*15+(((Number)c.get("soreness")).doubleValue()-3)*10;
  risk=Math.max(0,Math.min(100,risk));
  if(risk>=50){
   String severity=risk>=80?"CRITICAL":risk>=65?"HIGH":"MEDIUM";
   jdbc.update("""
    INSERT INTO retention_alerts(id,trainer_id,client_id,alert_type,severity,score,reason,business_unit_id)
    SELECT :id,ts.trainer_id,:client,'CHECKIN_RISK',:severity,:score,'Sinais recentes de baixa recuperação/bem-estar',ts.business_unit_id
    FROM training_sessions ts JOIN training_client tc ON tc.training_id=ts.id
    WHERE tc.client_id=:client ORDER BY ts.start_time DESC LIMIT 1
    ON CONFLICT DO NOTHING
    """,Map.of("id",UUID.randomUUID().toString(),"client",client,"severity",severity,"score",risk));
  }
 }
 private void validate(Integer x){if(x!=null&&(x<1||x>5))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
 private String clientId(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private Map<String,Object> one(String sql,Map<String,Object> p){try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
}
