package com.dev.quikkkk.modules.expansion.service;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class GamificationAwardService {
 private final NamedParameterJdbcTemplate jdbc;
 public GamificationAwardService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional
 public void awardWorkout(String clientId,String workoutLogId){
  jdbc.update("""
   INSERT INTO gamification_accounts(id,client_id,points,level,current_streak_days,best_streak_days)
   VALUES(:id,:client,0,1,0,0) ON CONFLICT(client_id) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"client",clientId));
  Map<String,Object> acc=jdbc.queryForMap("SELECT id FROM gamification_accounts WHERE client_id=:client FOR UPDATE",Map.of("client",clientId));
  int inserted=jdbc.update("""
   INSERT INTO gamification_events(id,account_id,event_type,source_key,points)
   VALUES(:id,:account,'WORKOUT_COMPLETED','WORKOUT:'||:workout,10)
   ON CONFLICT(account_id,event_type,source_key) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"account",acc.get("id"),"workout",workoutLogId));
  if(inserted>0) recalculate((String)acc.get("id"));
 }

 private void recalculate(String accountId){
  jdbc.update("""
   UPDATE gamification_accounts SET points=(SELECT COALESCE(SUM(points),0) FROM gamification_events WHERE account_id=:id),
   level=GREATEST(1,FLOOR((SELECT COALESCE(SUM(points),0) FROM gamification_events WHERE account_id=:id)/100)+1)
   WHERE id=:id
   """,Map.of("id",accountId));
 }
}