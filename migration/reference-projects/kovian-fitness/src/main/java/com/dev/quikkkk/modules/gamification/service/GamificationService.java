package com.dev.quikkkk.modules.gamification.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class GamificationService {
 private final NamedParameterJdbcTemplate jdbc; private final ClientProfileUtils clients; private final ObjectMapper mapper;
 private static final Map<String,Integer> POINTS=Map.of("WORKOUT_COMPLETED",50,"CHECKIN_COMPLETED",10,"SESSION_ATTENDED",30,"NUTRITION_FEEDBACK",10,"WATER_TARGET_REACHED",15,"GOAL_COMPLETED",40);

 @Transactional
 public Map<String,Object> recordEvent(UserPrincipal p,String type,String source,String referenceId,Map<String,Object> metadata){
  String clientId=clientId(p); String eventType=type==null? "":type.trim().toUpperCase(Locale.ROOT);
  if(!POINTS.containsKey(eventType)) throw new IllegalArgumentException("Unsupported gamification event");
  if(source==null||source.isBlank()) throw new IllegalArgumentException("Missing event source");
  if(referenceId==null||referenceId.isBlank()) throw new IllegalArgumentException("Missing event reference");
  int points=POINTS.get(eventType);
  String hash=hash(clientId+"|"+eventType+"|"+source+"|"+String.valueOf(referenceId));
  int inserted=jdbc.update("""
   INSERT INTO gamification_events(id,client_id,event_type,source,reference_id,event_date,points,event_hash,metadata)
   VALUES(:id,:client,:type,:source,:reference,CURRENT_DATE,:points,:hash,CAST(:metadata AS jsonb))
   ON CONFLICT(event_hash) DO NOTHING
   """,new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("client",clientId)
   .addValue("type",eventType).addValue("source",source==null?"APP":source).addValue("reference",referenceId)
   .addValue("points",points).addValue("hash",hash).addValue("metadata",json(metadata)));
  if(inserted==0)return summary(p);
  ensureProfile(clientId);
  Map<String,Object> profile=jdbc.queryForMap("SELECT * FROM gamification_profiles WHERE client_id=:client FOR UPDATE",Map.of("client",clientId));
  LocalDate last=profile.get("last_activity_date")==null?null:((java.sql.Date)profile.get("last_activity_date")).toLocalDate();
  int streak=((Number)profile.get("current_streak")).intValue();
  if(last==null||last.equals(LocalDate.now().minusDays(1)))streak++; else if(!last.equals(LocalDate.now()))streak=1;
  int level=(int)Math.floor(((Number)profile.get("total_points")).longValue()+points)/250+1;
  int longest=Math.max(((Number)profile.get("longest_streak")).intValue(),streak);
  jdbc.update("UPDATE gamification_profiles SET total_points=total_points+:points,current_streak=:streak,longest_streak=:longest,level=:level,last_activity_date=CURRENT_DATE,last_modified_date=CURRENT_TIMESTAMP WHERE client_id=:client",
   Map.of("points",points,"streak",streak,"longest",longest,"level",level,"client",clientId));
  awardBadges(clientId); return summary(p);
 }

 @Transactional public Map<String,Object> home(UserPrincipal p){String id=clientId(p);ensureProfile(id);return summary(p);}
 @Transactional(readOnly=true) public List<Map<String,Object>> events(UserPrincipal p,int days){String id=clientId(p);return jdbc.queryForList("SELECT id,event_type eventType,source,reference_id referenceId,event_date eventDate,points,created_date createdDate FROM gamification_events WHERE client_id=:client AND event_date>=CURRENT_DATE-(:days*INTERVAL '1 day')::interval ORDER BY created_date DESC",Map.of("client",id,"days",Math.max(1,Math.min(days,90))));}
 @Transactional public Map<String,Object> setOptOut(UserPrincipal p,boolean value){String id=clientId(p);ensureProfile(id);jdbc.update("UPDATE gamification_profiles SET opt_out=:value,last_modified_date=CURRENT_TIMESTAMP WHERE client_id=:client",Map.of("value",value,"client",id));return summary(p);}
 @Transactional public Map<String,Object> joinChallenge(UserPrincipal p,String challengeId){String id=clientId(p);jdbc.update("INSERT INTO gamification_challenge_participants(id,challenge_id,client_id) VALUES(:id,:challenge,:client) ON CONFLICT DO NOTHING",Map.of("id",UUID.randomUUID().toString(),"challenge",challengeId,"client",id));return challenge(challengeId,id);}
 @Transactional public Map<String,Object> createChallenge(UserPrincipal p,Map<String,Object> body){if(p==null||!p.roles().contains("TRAINER"))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);String trainer=trainerId(p);String name=required(body,"name"),description=Optional.ofNullable(text(body,"description")).orElse("");LocalDate start=LocalDate.parse(required(body,"startsOn"));LocalDate end=LocalDate.parse(required(body,"endsOn"));int target=Integer.parseInt(required(body,"targetPoints"));String id=UUID.randomUUID().toString();jdbc.update("INSERT INTO gamification_challenges(id,trainer_id,name,description,starts_on,ends_on,target_points) VALUES(:id,:trainer,:name,:description,:start,:end,:target)",Map.of("id",id,"trainer",trainer,"name",name,"description",description,"start",start,"end",end,"target",target));return Map.of("challengeId",id,"status","CREATED");}
 @Transactional(readOnly=true) public List<Map<String,Object>> challenges(UserPrincipal p){String id=clientId(p);return jdbc.queryForList("""
 SELECT c.id,c.name,c.description,c.starts_on startsOn,c.ends_on endsOn,c.target_points targetPoints,c.active,
 COALESCE((SELECT SUM(e.points) FROM gamification_events e WHERE e.client_id=:client AND e.event_date BETWEEN c.starts_on AND c.ends_on),0) progress,
 EXISTS(SELECT 1 FROM gamification_challenge_participants cp WHERE cp.challenge_id=c.id AND cp.client_id=:client) joined
 FROM gamification_challenges c WHERE c.active=true AND c.ends_on>=CURRENT_DATE ORDER BY c.ends_on""",Map.of("client",id));}
 @Transactional(readOnly=true) public List<Map<String,Object>> rewards(UserPrincipal p){String id=clientId(p);return jdbc.queryForList("""
 SELECT r.id,r.name,r.description,r.reward_type rewardType,r.threshold_points thresholdPoints,r.threshold_level thresholdLevel,
 EXISTS(SELECT 1 FROM gamification_client_rewards cr WHERE cr.reward_id=r.id AND cr.client_id=:client) claimed,
 ((SELECT total_points FROM gamification_profiles WHERE client_id=:client)>=COALESCE(r.threshold_points,0) AND (SELECT level FROM gamification_profiles WHERE client_id=:client)>=COALESCE(r.threshold_level,0)) available
 FROM gamification_rewards r WHERE r.active=true ORDER BY r.threshold_points NULLS LAST,r.name""",Map.of("client",id));}
 @Transactional public Map<String,Object> claimReward(UserPrincipal p,String rewardId){String id=clientId(p);Map<String,Object> r=jdbc.queryForMap("SELECT id,name,threshold_points thresholdPoints,threshold_level thresholdLevel FROM gamification_rewards WHERE id=:id AND active=true",Map.of("id",rewardId));Map<String,Object> profile=jdbc.queryForMap("SELECT total_points,level FROM gamification_profiles WHERE client_id=:client",Map.of("client",id));if(((Number)profile.get("total_points")).longValue()<num(r.get("thresholdPoints"))||((Number)profile.get("level")).intValue()<num(r.get("thresholdLevel")))throw new IllegalStateException("Reward not available");jdbc.update("INSERT INTO gamification_client_rewards(id,client_id,reward_id) VALUES(:id,:client,:reward) ON CONFLICT(client_id,reward_id) DO NOTHING",Map.of("id",UUID.randomUUID().toString(),"client",id,"reward",rewardId));return Map.of("rewardId",rewardId,"status","CLAIMED");}
 @Transactional(readOnly=true) public List<Map<String,Object>> leaderboard(UserPrincipal p,int limit){clientId(p);return jdbc.queryForList("SELECT ROW_NUMBER() OVER(ORDER BY total_points DESC) position,total_points points,level,current_streak FROM gamification_profiles WHERE opt_out=false ORDER BY total_points DESC LIMIT :limit",Map.of("limit",Math.max(1,Math.min(limit,50))));}
 @Transactional(readOnly=true) public List<Map<String,Object>> badges(UserPrincipal p){String id=clientId(p);return jdbc.queryForList("""
 SELECT b.code,b.name,b.description,b.icon,b.threshold_points thresholdPoints,b.threshold_streak thresholdStreak,
 EXISTS(SELECT 1 FROM gamification_client_badges cb WHERE cb.badge_id=b.id AND cb.client_id=:client) earned
 FROM gamification_badges b WHERE b.active=true ORDER BY b.threshold_points NULLS LAST,b.threshold_streak NULLS LAST,b.name""",Map.of("client",id));}

private String trainerId(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:user AND active=true",Map.of("user",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}}
 private String required(Map<String,Object> b,String k){String v=text(b,k);if(v==null||v.isBlank())throw new IllegalArgumentException("Missing "+k);return v;}
 private String text(Map<String,Object> b,String k){Object v=b.get(k);return v==null?null:String.valueOf(v);}
 private long num(Object v){return v==null?0:((Number)v).longValue();}
 private Map<String,Object> summary(UserPrincipal p){String id=clientId(p);ensureProfile(id);Map<String,Object> profile=jdbc.queryForMap("SELECT total_points,current_streak,longest_streak,level,opt_out,last_activity_date lastActivityDate FROM gamification_profiles WHERE client_id=:client",Map.of("client",id));return Map.of("profile",profile,"badges",badges(p),"rewards",rewards(p),"recentEvents",events(p,14));}
 private Map<String,Object> challenge(String cid,String client){return jdbc.queryForMap("SELECT c.id,c.name,c.target_points targetPoints,COALESCE((SELECT SUM(points) FROM gamification_events WHERE client_id=:client AND event_date BETWEEN c.starts_on AND c.ends_on),0) progress FROM gamification_challenges c WHERE c.id=:id",Map.of("id",cid,"client",client));}
 private void awardBadges(String client){Map<String,Object> p=jdbc.queryForMap("SELECT total_points,current_streak FROM gamification_profiles WHERE client_id=:client",Map.of("client",client));jdbc.update("""
 INSERT INTO gamification_client_badges(id,client_id,badge_id) SELECT :id,:client,b.id FROM gamification_badges b WHERE b.active=true AND (b.threshold_points IS NULL OR b.threshold_points<=:points) AND (b.threshold_streak IS NULL OR b.threshold_streak<=:streak) ON CONFLICT(client_id,badge_id) DO NOTHING""",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("client",client).addValue("points",p.get("total_points")).addValue("streak",p.get("current_streak")));}
 private void ensureProfile(String id){jdbc.update("INSERT INTO gamification_profiles(id,client_id) VALUES(:id,:client) ON CONFLICT(client_id) DO NOTHING",Map.of("id",UUID.randomUUID().toString(),"client",id));}
 private String clientId(UserPrincipal p){try{return clients.getCurrentClientProfile().getId();}catch(Exception e){throw new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND);}}
 private String json(Object v){try{return mapper.writeValueAsString(v==null?Map.of():v);}catch(Exception e){return "{}";}}
 private String hash(String s){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
