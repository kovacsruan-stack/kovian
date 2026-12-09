package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class PublicAcquisitionService {
 private final NamedParameterJdbcTemplate jdbc;
 public PublicAcquisitionService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public Map<String,Object> publicProfile(String slug){
  Map<String,Object> profile=one("""
   SELECT p.id,p.trainer_id,p.slug,p.headline,p.bio,p.specialties,p.contact_url,
          p.logo_url,p.primary_color,p.secondary_color,t.display_name
   FROM public_trainer_profiles p
   JOIN trainer_profiles t ON t.id=p.trainer_id
   WHERE lower(p.slug)=lower(:slug) AND p.published=true AND t.active=true
   """,Map.of("slug",slug));
  Map<String,Object> out=new LinkedHashMap<>(profile);
  out.put("products",jdbc.queryForList("""
   SELECT id,name,description,product_type,price
   FROM digital_products
   WHERE trainer_id=:trainer AND active=true
   ORDER BY created_date DESC,id DESC
   """,Map.of("trainer",profile.get("trainer_id"))));
  return out;
 }

 @Transactional
 public Map<String,Object> upsertProfile(UserPrincipal p,Map<String,Object> body){
  String trainer=trainerId(p);
  String slug=required((String)body.get("slug"),100).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]","-").replaceAll("-+","-");
  if(slug.isBlank())throw invalid();
  String id=jdbc.query("""
   SELECT id FROM public_trainer_profiles WHERE trainer_id=:trainer
   """,Map.of("trainer",trainer),rs->rs.next()?rs.getString(1):null);
  MapSqlParameterSource params=new MapSqlParameterSource().addValue("trainer",trainer).addValue("slug",slug)
   .addValue("headline",trim(body.get("headline"),180)).addValue("bio",trim(body.get("bio"),5000))
   .addValue("specialties",trim(body.get("specialties"),1000)).addValue("contact_url",trim(body.get("contactUrl"),500))
   .addValue("logo_url",trim(body.get("logoUrl"),1000)).addValue("primary_color",trim(body.get("primaryColor"),20))
   .addValue("secondary_color",trim(body.get("secondaryColor"),20)).addValue("published",Boolean.TRUE.equals(body.get("published")));
  try{
   if(id==null){
    id=UUID.randomUUID().toString(); params.addValue("id",id);
    jdbc.update("""
     INSERT INTO public_trainer_profiles(id,trainer_id,slug,headline,bio,specialties,contact_url,logo_url,primary_color,secondary_color,published)
     VALUES(:id,:trainer,:slug,:headline,:bio,:specialties,:contact_url,:logo_url,:primary_color,:secondary_color,:published)
     """,params);
   }else{
    params.addValue("id",id);
    jdbc.update("""
     UPDATE public_trainer_profiles SET slug=:slug,headline=:headline,bio=:bio,specialties=:specialties,
       contact_url=:contact_url,logo_url=:logo_url,primary_color=:primary_color,secondary_color=:secondary_color,
       published=:published,last_modified_date=CURRENT_TIMESTAMP
     WHERE id=:id AND trainer_id=:trainer
     """,params);
   }
  }catch(Exception e){throw invalid();}
  return one("SELECT * FROM public_trainer_profiles WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public Map<String,Object> captureLead(String slug,String name,String email,String phone,String source,String notes){
  Map<String,Object> profile=one("""
   SELECT p.trainer_id FROM public_trainer_profiles p
   JOIN trainer_profiles t ON t.id=p.trainer_id
   WHERE lower(p.slug)=lower(:slug) AND p.published=true AND t.active=true
   """,Map.of("slug",slug));
  String leadName=required(name,160);
  if((email==null||email.isBlank())&&(phone==null||phone.isBlank()))throw invalid();
  String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO growth_leads(id,trainer_id,name,email,phone,source,status,notes)
   VALUES(:id,:trainer,:name,:email,:phone,:source,:status,:notes)
   """,new MapSqlParameterSource().addValue("id",id).addValue("trainer",profile.get("trainer_id"))
    .addValue("name",leadName).addValue("email",trim(email,180)).addValue("phone",trim(phone,30))
    .addValue("source",trim(source,80)==null?"PUBLIC_PROFILE":trim(source,80)).addValue("status",initialStage((String)profile.get("trainer_id")))
    .addValue("notes",trim(notes,2000)));
  return one("SELECT id,name,email,phone,source,status,created_date FROM growth_leads WHERE id=:id",Map.of("id",id));
 }

 private String initialStage(String trainer){
  String stage=jdbc.queryForObject("SELECT name FROM sales_funnel_stages WHERE trainer_id=:trainer AND active=true ORDER BY position,id LIMIT 1",Map.of("trainer",trainer),String.class);
  if(stage==null)throw invalid(); return stage;
 }
 private String trainerId(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private String required(String s,int max){if(s==null||s.isBlank()||s.trim().length()>max)throw invalid();return s.trim();}
 private String trim(Object v,int max){if(v==null)return null;String s=v.toString().trim();return s.isBlank()?null:(s.length()>max?null:s);}
 private Map<String,Object> one(String sql,Map<String,Object> p){try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private BusinessException invalid(){return new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
}
