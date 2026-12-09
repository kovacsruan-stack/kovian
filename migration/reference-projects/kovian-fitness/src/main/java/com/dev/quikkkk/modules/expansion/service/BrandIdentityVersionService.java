package com.dev.quikkkk.modules.expansion.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.dev.quikkkk.core.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandIdentityVersionService {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy access;
 private final ObjectMapper mapper;
 private final BrandEntitlementService entitlements;

 @Transactional
 public void snapshot(UserPrincipal p, Map<String,Object> brand){
  String unit=access.resolve(p);
  Integer next=jdbc.queryForObject("SELECT COALESCE(MAX(version_number),0)+1 FROM brand_identity_versions WHERE business_unit_id=:unit",Map.of("unit",unit),Integer.class);
  try{
   String json=mapper.writeValueAsString(brand);
   jdbc.update("INSERT INTO brand_identity_versions(id,business_unit_id,version_number,snapshot_json,created_date,created_by) VALUES(:id,:unit,:version,:json,CURRENT_TIMESTAMP,:user)",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("unit",unit).addValue("version",next).addValue("json",json).addValue("user",p.id()));
  }catch(Exception e){throw new IllegalStateException("Unable to snapshot brand identity",e);}
 }
 @Transactional(readOnly=true)
 public List<Map<String,Object>> list(UserPrincipal p){
  String unit=access.resolve(p);
  return jdbc.query("SELECT id,version_number,created_date,created_by FROM brand_identity_versions WHERE business_unit_id=:unit ORDER BY version_number DESC LIMIT 20",Map.of("unit",unit),(rs,n)->Map.of("id",rs.getString("id"),"versionNumber",rs.getInt("version_number"),"createdDate",String.valueOf(rs.getTimestamp("created_date")),"createdBy",rs.getString("created_by")));
 }
 @Transactional
 public Map<String,Object> rollback(UserPrincipal p,String id){
  if(!entitlements.allows(p,"canRollback")) throw new IllegalStateException("Seu plano não inclui histórico e restauração de identidade.");
  String unit=access.resolve(p);
  Map<String,Object> current=jdbc.queryForMap("SELECT * FROM brand_identities WHERE business_unit_id=:unit",Map.of("unit",unit));
  Map<String,Object> currentSnapshot=new LinkedHashMap<>(); currentSnapshot.put("displayName",current.get("display_name")); currentSnapshot.put("logoUrl",current.get("logo_url")); currentSnapshot.put("iconUrl",current.get("icon_url")); currentSnapshot.put("coverUrl",current.get("cover_url")); currentSnapshot.put("primaryColor",current.get("primary_color")); currentSnapshot.put("secondaryColor",current.get("secondary_color")); currentSnapshot.put("accentColor",current.get("accent_color")); currentSnapshot.put("backgroundColor",current.get("background_color")); currentSnapshot.put("surfaceColor",current.get("surface_color")); currentSnapshot.put("textColor",current.get("text_color")); currentSnapshot.put("mutedTextColor",current.get("muted_text_color")); currentSnapshot.put("themeMode",current.get("theme_mode")); currentSnapshot.put("radiusScale",current.get("radius_scale")); currentSnapshot.put("fontFamily",current.get("font_family")); currentSnapshot.put("poweredByVisible",current.get("powered_by_visible")); currentSnapshot.put("aiGenerated",current.get("ai_generated")); snapshot(p,currentSnapshot);
  Map<String,Object> row=jdbc.queryForMap("SELECT snapshot_json FROM brand_identity_versions WHERE id=:id AND business_unit_id=:unit",Map.of("id",id,"unit",unit));
  try{
   Map<String,Object> snapshot=mapper.readValue((String)row.get("snapshot_json"),new TypeReference<Map<String,Object>>(){});
   jdbc.update("UPDATE brand_identities SET display_name=:display_name,logo_url=:logo_url,icon_url=:icon_url,cover_url=:cover_url,primary_color=:primary_color,secondary_color=:secondary_color,accent_color=:accent_color,background_color=:background_color,surface_color=:surface_color,text_color=:text_color,muted_text_color=:muted_text_color,theme_mode=:theme_mode,radius_scale=:radius_scale,font_family=:font_family,powered_by_visible=:powered_by_visible,ai_generated=:ai_generated WHERE business_unit_id=:unit",new MapSqlParameterSource()
    .addValue("unit",unit).addValue("display_name",snapshot.get("displayName")).addValue("logo_url",snapshot.get("logoUrl")).addValue("icon_url",snapshot.get("iconUrl")).addValue("cover_url",snapshot.get("coverUrl")).addValue("primary_color",snapshot.get("primaryColor")).addValue("secondary_color",snapshot.get("secondaryColor")).addValue("accent_color",snapshot.get("accentColor")).addValue("background_color",snapshot.get("backgroundColor")).addValue("surface_color",snapshot.get("surfaceColor")).addValue("text_color",snapshot.get("textColor")).addValue("muted_text_color",snapshot.get("mutedTextColor")).addValue("theme_mode",snapshot.get("themeMode")).addValue("radius_scale",snapshot.get("radiusScale")).addValue("font_family",snapshot.get("fontFamily")).addValue("powered_by_visible",snapshot.get("poweredByVisible")).addValue("ai_generated",snapshot.get("aiGenerated")));
   return snapshot;
  }catch(Exception e){throw new IllegalStateException("Unable to rollback brand identity",e);}
 }
}