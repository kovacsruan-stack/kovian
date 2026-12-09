package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class ContentCommerceManagementService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy unitPolicy;
 public ContentCommerceManagementService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional(readOnly=true)
 public Map<String,Object> dashboard(UserPrincipal p){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p); Map<String,Object> out=new LinkedHashMap<>();
  out.put("products",jdbc.queryForList("SELECT id,name,description,product_type,price,active,created_date FROM digital_products WHERE trainer_id=:trainer AND business_unit_id=:unit ORDER BY created_date DESC,id DESC",Map.of("trainer",trainer,"unit",unit)));
  out.put("courses",jdbc.queryForList("SELECT c.id,c.title,c.description,c.published,c.product_id,dp.name product_name,COUNT(cl.id) lesson_count FROM courses c LEFT JOIN digital_products dp ON dp.id=c.product_id LEFT JOIN course_lessons cl ON cl.course_id=c.id WHERE c.trainer_id=:trainer AND c.business_unit_id=:unit GROUP BY c.id,c.title,c.description,c.published,c.product_id,dp.name ORDER BY c.created_date DESC,c.id DESC",Map.of("trainer",trainer,"unit",unit)));
  return out;
 }

 @Transactional
 public Map<String,Object> createProduct(UserPrincipal p,Map<String,Object> body){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p),name=text(body,"name"),type=text(body,"productType"); Object price=body.get("price");
  if(name.isBlank()||type.isBlank()||!(price instanceof Number)||((Number)price).doubleValue()<0)throw invalid();
  String id=UUID.randomUUID().toString();
  jdbc.update("INSERT INTO digital_products(id,trainer_id,name,description,product_type,price,active,business_unit_id) VALUES(:id,:trainer,:name,:description,:type,:price,true,:unit)",
   new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("name",name.trim()).addValue("description",body.get("description")).addValue("type",type.trim().toUpperCase(Locale.ROOT)).addValue("price",price).addValue("unit",unit));
  return one("SELECT * FROM digital_products WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",id,"trainer",trainer,"unit",unit));
 }

 @Transactional
 public Map<String,Object> createCourse(UserPrincipal p,Map<String,Object> body){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p),title=text(body,"title"); if(title.isBlank())throw invalid();
  String productId=body.get("productId")==null?null:String.valueOf(body.get("productId"));
  if(productId!=null)one("SELECT id FROM digital_products WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit AND active=true",Map.of("id",productId,"trainer",trainer,"unit",unit));
  String id=UUID.randomUUID().toString();
  jdbc.update("INSERT INTO courses(id,trainer_id,product_id,title,description,published,business_unit_id) VALUES(:id,:trainer,:product,:title,:description,false,:unit)",
   new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("product",productId).addValue("title",title.trim()).addValue("description",body.get("description")).addValue("unit",unit));
  return one("SELECT * FROM courses WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",id,"trainer",trainer,"unit",unit));
 }

 @Transactional
 public Map<String,Object> createLesson(UserPrincipal p,String courseId,Map<String,Object> body){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p); one("SELECT id FROM courses WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",courseId,"trainer",trainer,"unit",unit));
  String title=text(body,"title"); Object position=body.get("position"); if(title.isBlank()||!(position instanceof Number)||((Number)position).intValue()<0)throw invalid();
  String id=UUID.randomUUID().toString();
  try{jdbc.update("INSERT INTO course_lessons(id,course_id,title,content,position,published,trainer_id) VALUES(:id,:course,:title,:content,:position,false,:trainer)",
   new MapSqlParameterSource().addValue("id",id).addValue("course",courseId).addValue("title",title.trim()).addValue("content",body.get("content")).addValue("position",((Number)position).intValue()).addValue("trainer",trainer));}
  catch(Exception e){throw invalid();}
  return one("SELECT * FROM course_lessons WHERE id=:id AND trainer_id=:trainer",Map.of("id",id,"trainer",trainer));
 }

 @Transactional
 public Map<String,Object> publishCourse(UserPrincipal p,String courseId,boolean published){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p); one("SELECT id FROM courses WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",courseId,"trainer",trainer,"unit",unit));
  if(published&&jdbc.queryForObject("SELECT COUNT(*) FROM course_lessons WHERE course_id=:course AND published=true",Map.of("course",courseId),Integer.class)==0)throw invalid();
  jdbc.update("UPDATE courses SET published=:published WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("published",published,"id",courseId,"trainer",trainer,"unit",unit));
  return one("SELECT * FROM courses WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",courseId,"trainer",trainer,"unit",unit));
 }

 @Transactional
 public Map<String,Object> publishLesson(UserPrincipal p,String lessonId,boolean published){
  String trainer=trainerId(p),unit=unitPolicy.resolve(p);
  one("SELECT cl.id FROM course_lessons cl JOIN courses c ON c.id=cl.course_id WHERE cl.id=:id AND c.trainer_id=:trainer AND c.business_unit_id=:unit",Map.of("id",lessonId,"trainer",trainer,"unit",unit));
  jdbc.update("UPDATE course_lessons SET published=:published WHERE id=:id AND trainer_id=:trainer",Map.of("published",published,"id",lessonId,"trainer",trainer));
  return one("SELECT * FROM course_lessons WHERE id=:id AND trainer_id=:trainer",Map.of("id",lessonId,"trainer",trainer));
 }
 private String text(Map<String,Object>b,String k){Object v=b.get(k);return v==null?"":String.valueOf(v);}
 private BusinessException invalid(){return new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
 private String trainerId(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private Map<String,Object> one(String sql,Map<String,Object>p){try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
}
