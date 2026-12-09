package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class LearningJourneyService {
 private final NamedParameterJdbcTemplate jdbc;
 public LearningJourneyService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public List<Map<String,Object>> catalog(UserPrincipal p,int page,int size){
  String uid=p.id(); int limit=Math.min(Math.max(size,1),50),offset=Math.max(page,0)*limit;
  return jdbc.queryForList("""
   SELECT c.id,c.title,c.description,c.published,c.created_date,dp.id product_id,dp.name product_name,
          dp.price,COALESCE(x.total_lessons,0) total_lessons,
          COALESCE(x.completed_lessons,0) completed_lessons
   FROM courses c
   LEFT JOIN digital_products dp ON dp.id=c.product_id
   LEFT JOIN (
     SELECT cl.course_id,COUNT(*) total_lessons,
       COUNT(clp.id) FILTER(WHERE clp.completed=true) completed_lessons
     FROM course_lessons cl
     LEFT JOIN course_lesson_progress clp ON clp.lesson_id=cl.id AND clp.user_id=:uid
     GROUP BY cl.course_id
   ) x ON x.course_id=c.id
   WHERE c.published=true
   ORDER BY c.created_date DESC,c.id DESC LIMIT :limit OFFSET :offset
   """,new MapSqlParameterSource().addValue("uid",uid).addValue("limit",limit).addValue("offset",offset));
 }

 @Transactional(readOnly=true)
 public Map<String,Object> course(UserPrincipal p,String courseId){
  Map<String,Object> course=one("""
   SELECT c.*,dp.name product_name,dp.price,
    EXISTS(SELECT 1 FROM product_purchases pp WHERE pp.product_id=c.product_id AND pp.buyer_user_id=:uid AND pp.status='PAID') purchased
   FROM courses c LEFT JOIN digital_products dp ON dp.id=c.product_id
   WHERE c.id=:course AND c.published=true
   """,Map.of("course",courseId,"uid",p.id()));
  boolean purchased=Boolean.TRUE.equals(course.get("purchased"));
  Map<String,Object> out=new LinkedHashMap<>(course);
  List<Map<String,Object>> lessons=jdbc.queryForList("""
   SELECT cl.id,cl.title,cl.content,cl.position,cl.published,
          COALESCE(clp.completed,false) completed,clp.completed_at
   FROM course_lessons cl
   LEFT JOIN course_lesson_progress clp ON clp.lesson_id=cl.id AND clp.user_id=:uid
   WHERE cl.course_id=:course AND cl.published=true
   ORDER BY cl.position ASC,cl.id ASC
   """,Map.of("course",courseId,"uid",p.id()));
  if(!purchased) lessons=lessons.stream().map(x->{
   Map<String,Object> copy=new LinkedHashMap<>(x); copy.put("content",null); return copy;
  }).toList();
  out.put("lessons",lessons);
  return out;
 }

 @Transactional
 public Map<String,Object> completeLesson(UserPrincipal p,String lessonId){
  Map<String,Object> lesson=one("""
   SELECT cl.id,cl.course_id,c.product_id
   FROM course_lessons cl JOIN courses c ON c.id=cl.course_id
   WHERE cl.id=:lesson AND cl.published=true AND c.published=true
   """,Map.of("lesson",lessonId));
  String product=(String)lesson.get("product_id");
  if(product!=null){
   Integer paid=jdbc.queryForObject("""
    SELECT COUNT(*) FROM product_purchases
    WHERE product_id=:product AND buyer_user_id=:uid AND status='PAID'
    """,Map.of("product",product,"uid",p.id()),Integer.class);
   if(paid==null||paid==0)throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  }
  jdbc.update("""
   INSERT INTO course_lesson_progress(id,user_id,lesson_id,completed,completed_at)
   VALUES(:id,:uid,:lesson,true,CURRENT_TIMESTAMP)
   ON CONFLICT(user_id,lesson_id) DO UPDATE SET completed=true,completed_at=CURRENT_TIMESTAMP
   """,Map.of("id",UUID.randomUUID().toString(),"uid",p.id(),"lesson",lessonId));
  awardLearning(p.id(), lessonId);
  return one("SELECT * FROM course_lesson_progress WHERE user_id=:uid AND lesson_id=:lesson",
    Map.of("uid",p.id(),"lesson",lessonId));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> myLearning(UserPrincipal p){
  return jdbc.queryForList("""
   SELECT c.id,c.title,dp.id product_id,dp.name product_name,
          COUNT(cl.id) total_lessons,
          COUNT(clp.id) FILTER(WHERE clp.completed=true) completed_lessons,
          CASE WHEN COUNT(cl.id)=0 THEN 0
               ELSE ROUND(COUNT(clp.id) FILTER(WHERE clp.completed=true)*100.0/COUNT(cl.id),2) END progress_percent
   FROM product_purchases pp
   JOIN digital_products dp ON dp.id=pp.product_id
   JOIN courses c ON c.product_id=dp.id
   LEFT JOIN course_lessons cl ON cl.course_id=c.id AND cl.published=true
   LEFT JOIN course_lesson_progress clp ON clp.lesson_id=cl.id AND clp.user_id=pp.buyer_user_id
   WHERE pp.buyer_user_id=:uid AND pp.status='PAID'
   GROUP BY c.id,c.title,dp.id,dp.name
   ORDER BY c.id DESC
   """,Map.of("uid",p.id()));
 }

 private void awardLearning(String userId,String lessonId){
  jdbc.update("""
    INSERT INTO gamification_accounts(id,client_id,points,level,current_streak_days,best_streak_days)
   SELECT :id,cp.id,0,1,0,0 FROM client_profiles cp WHERE cp.user_id=:uid
   ON CONFLICT(client_id) DO NOTHING""",Map.of("id",UUID.randomUUID().toString(),"uid",userId));
  Map<String,Object> account=jdbc.queryForMap("SELECT ga.id FROM gamification_accounts ga JOIN client_profiles cp ON cp.id=ga.client_id WHERE cp.user_id=:uid FOR UPDATE",Map.of("uid",userId));
  int inserted=jdbc.update("""
    INSERT INTO gamification_events(id,account_id,event_type,source_key,points)
   VALUES(:id,:account,'LESSON_COMPLETED','LESSON:'||:lesson,5)
   ON CONFLICT(account_id,event_type,source_key) DO NOTHING""",Map.of("id",UUID.randomUUID().toString(),"account",account.get("id"),"lesson",lessonId));
   if(inserted==1) jdbc.update("UPDATE gamification_accounts SET points=points+5,level=GREATEST(1,((points+5)/100)+1) WHERE id=:id",Map.of("id",account.get("id")));
 }
 private Map<String,Object> one(String sql,Map<String,Object> p){
  try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
