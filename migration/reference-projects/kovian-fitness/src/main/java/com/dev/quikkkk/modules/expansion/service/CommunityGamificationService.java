package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class CommunityGamificationService {
 private final NamedParameterJdbcTemplate jdbc;
 public CommunityGamificationService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional
 public Map<String,Object> home(UserPrincipal p){
  String client=clientId(p);
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("posts",jdbc.queryForList("""
   SELECT cp.*,u.contact_email AS author_email,
    (SELECT COUNT(*) FROM community_comments cc WHERE cc.post_id=cp.id) comments_count,
    (SELECT COUNT(*) FROM community_reactions cr WHERE cr.post_id=cp.id) reactions_count
   FROM community_posts cp JOIN users u ON u.id=cp.author_user_id
   WHERE cp.visibility='COMMUNITY' ORDER BY cp.created_date DESC,cp.id DESC LIMIT 50
   """,Map.of()));
  out.put("challenges",jdbc.queryForList("""
   SELECT c.*,COALESCE(cp.progress,0) progress,COALESCE(cp.completed,false) completed
   FROM challenges c LEFT JOIN challenge_participants cp ON cp.challenge_id=c.id AND cp.client_id=:client
   WHERE c.active=true AND c.starts_at<=CURRENT_TIMESTAMP AND c.ends_at>CURRENT_TIMESTAMP
   ORDER BY c.ends_at ASC,c.id DESC
   """,Map.of("client",client)));
  out.put("gamification",ensureAccount(client));
  out.put("streak",first("SELECT * FROM client_streaks WHERE client_id=:client",Map.of("client",client)));
  out.put("benefits",jdbc.queryForList("""
   SELECT cb.*,CASE WHEN br.id IS NULL THEN false ELSE true END redeemed
   FROM client_benefits cb LEFT JOIN benefit_redemptions br
    ON br.benefit_id=cb.id AND br.client_id=:client
   WHERE cb.active=true ORDER BY cb.created_date DESC,cb.id DESC
   """,Map.of("client",client)));
  return out;
 }

 @Transactional
 public Map<String,Object> joinChallenge(UserPrincipal p,String challengeId){
  String client=clientId(p);
  one("SELECT id FROM challenges WHERE id=:id AND active=true AND starts_at<=CURRENT_TIMESTAMP AND ends_at>CURRENT_TIMESTAMP FOR UPDATE",Map.of("id",challengeId));
  String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO challenge_participants(id,challenge_id,client_id,progress,completed)
   VALUES(:id,:challenge,:client,0,false) ON CONFLICT(challenge_id,client_id) DO NOTHING
   """,Map.of("id",id,"challenge",challengeId,"client",client));
  return one("SELECT * FROM challenge_participants WHERE challenge_id=:challenge AND client_id=:client",Map.of("challenge",challengeId,"client",client));
 }

 @Transactional
 public Map<String,Object> react(UserPrincipal p,String postId,String type){
  String typeSafe=(type==null||type.isBlank())?"LIKE":type.trim().toUpperCase(Locale.ROOT);
  String id=UUID.randomUUID().toString();
  one("SELECT id FROM community_posts WHERE id=:id AND (visibility='COMMUNITY' OR author_user_id=:uid)",Map.of("id",postId,"uid",p.id()));
  jdbc.update("""
   INSERT INTO community_reactions(id,post_id,user_id,reaction_type)
   VALUES(:id,:post,:uid,:type) ON CONFLICT(post_id,user_id,reaction_type) DO NOTHING
   """,Map.of("id",id,"post",postId,"uid",p.id(),"type",typeSafe));
  return one("SELECT COUNT(*) count FROM community_reactions WHERE post_id=:post",Map.of("post",postId));
 }

 @Transactional
 public Map<String,Object> awardCheckin(UserPrincipal p,String checkinId){
  String client=clientId(p);
  one("SELECT id FROM client_checkins WHERE id=:id AND client_id=:client",Map.of("id",checkinId,"client",client));
  Map<String,Object> acc=ensureAccount(client);
  String accountId=(String)acc.get("id");
  int points=5;
  int inserted=jdbc.update("""
   INSERT INTO gamification_events(id,account_id,event_type,source_key,points)
   VALUES(:id,:account,'CHECKIN','CHECKIN:'||:checkin,5)
   ON CONFLICT(account_id,event_type,source_key) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"account",accountId,"checkin",checkinId));
  if(inserted>0) jdbc.update("""
   UPDATE gamification_accounts SET points=points+5,
    level=GREATEST(1,((points+5)/100)+1)
   WHERE id=:id
   """,Map.of("id",accountId));
  return account(client);
 }

 private Map<String,Object> ensureAccount(String client){
  jdbc.update("""
   INSERT INTO gamification_accounts(id,client_id,points,level,current_streak_days,best_streak_days)
   VALUES(:id,:client,0,1,0,0) ON CONFLICT(client_id) DO NOTHING
   """,Map.of("id",UUID.randomUUID().toString(),"client",client));
  return one("SELECT * FROM gamification_accounts WHERE client_id=:client FOR UPDATE",Map.of("client",client));
 }
 private Map<String,Object> account(String client){return ensureAccount(client);}
 private Map<String,Object> first(String sql,Map<String,Object> params){var rows=jdbc.queryForList(sql,params);return rows.isEmpty()?null:rows.get(0);}
 private String clientId(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private Map<String,Object> one(String sql,Map<String,Object> params){try{return jdbc.queryForMap(sql,params);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
}
