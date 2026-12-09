package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class BrandIdentityService {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy access;
 private final BrandIdentityVersionService versions;
 private final BrandEntitlementService entitlements;
 public BrandIdentityService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy access,BrandIdentityVersionService versions,BrandEntitlementService entitlements){this.jdbc=jdbc;this.access=access;this.versions=versions;this.entitlements=entitlements;}

 @Transactional
 public Map<String,Object> getOrCreate(UserPrincipal p){String unit=access.resolve(p);ensureExists(unit);return one(unit);}

 @Transactional
 public Map<String,Object> save(UserPrincipal p,Map<String,Object> b){
  String unit=access.resolve(p);ensureExists(unit);
  Map<String,Object> current=one(unit);
  Map<String,Object> effective=new LinkedHashMap<>(current);
  effective.putAll(b);
  effective.put("logoUrl",entitlements.allows(p,"canCustomizeLogo")?b.getOrDefault("logoUrl",current.get("logoUrl")):current.get("logoUrl"));
  effective.put("iconUrl",entitlements.allows(p,"canCustomizeIcon")?b.getOrDefault("iconUrl",current.get("iconUrl")):current.get("iconUrl"));
  effective.put("coverUrl",entitlements.allows(p,"canCustomizeCover")?b.getOrDefault("coverUrl",current.get("coverUrl")):current.get("coverUrl"));
  effective.put("fontFamily",entitlements.allows(p,"canCustomizeFont")?b.getOrDefault("fontFamily",current.get("fontFamily")):current.get("fontFamily"));
  effective.put("poweredByVisible",entitlements.allows(p,"canRemovePlatformBranding")?b.getOrDefault("poweredByVisible",current.get("poweredByVisible")):current.get("poweredByVisible"));
  effective.put("aiGenerated",b.getOrDefault("aiGenerated",current.get("aiGenerated")));
  if(!entitlements.allows(p,"canCustomizeColors")){
   effective.put("primaryColor",current.get("primaryColor"));effective.put("secondaryColor",current.get("secondaryColor"));effective.put("accentColor",current.get("accentColor"));
   effective.put("backgroundColor",current.get("backgroundColor"));effective.put("surfaceColor",current.get("surfaceColor"));effective.put("textColor",current.get("textColor"));effective.put("mutedTextColor",current.get("mutedTextColor"));
  }
  String[] tracked={"displayName","logoUrl","iconUrl","coverUrl","primaryColor","secondaryColor","accentColor","backgroundColor","surfaceColor","textColor","mutedTextColor","themeMode","radiusScale","fontFamily","poweredByVisible","aiGenerated"};
  boolean changed=Arrays.stream(tracked).anyMatch(k->!Objects.equals(current.get(k),effective.get(k)));
  if(changed) versions.snapshot(p,current);
  MapSqlParameterSource q=params(effective).addValue("unit",unit);
  jdbc.update("UPDATE brand_identities SET display_name=:display_name,logo_url=:logo_url,icon_url=:icon_url,cover_url=:cover_url,primary_color=:primary_color,secondary_color=:secondary_color,accent_color=:accent_color,background_color=:background_color,surface_color=:surface_color,text_color=:text_color,muted_text_color=:muted_text_color,theme_mode=:theme_mode,radius_scale=:radius_scale,font_family=:font_family,powered_by_visible=:powered_by_visible,ai_generated=:ai_generated WHERE business_unit_id=:unit",q);
  return one(unit);
 }

 @Transactional(readOnly=true)
 public Map<String,Object> suggest(UserPrincipal p,Map<String,Object> b){
  if(!entitlements.allows(p,"canUseAi")) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  access.resolve(p);
  String primary=cleanColor((String)b.get("primaryColor"),"#0f766e");
  int[] rgb=hex(primary); boolean dark=luminance(rgb)<0.45;
  return Map.of("primaryColor",primary,"secondaryColor",toHex((int)(rgb[0]*.75),(int)(rgb[1]*.75),(int)(rgb[2]*.75)),
   "accentColor",toHex(Math.min(255,rgb[0]+35),Math.min(255,rgb[1]+35),Math.min(255,rgb[2]+35)),
   "backgroundColor",dark?"#0b1220":"#f8fafc","surfaceColor",dark?"#111827":"#ffffff",
   "textColor",dark?"#f8fafc":"#0f172a","mutedTextColor",dark?"#94a3b8":"#64748b",
   "themeMode",dark?"DARK":"LIGHT","radiusScale","MEDIUM","fontFamily","Inter");
 }

 @Transactional(readOnly=true)
 public Map<String,Object> publicPlatform(){ensurePlatform();return platformMap(jdbc.queryForMap("SELECT * FROM platform_brand_settings WHERE id='default'",Map.of()));}

 @Transactional(readOnly=true)
 public Map<String,Object> platform(UserPrincipal p){requireAdmin(p);ensurePlatform();return platformMap(jdbc.queryForMap("SELECT * FROM platform_brand_settings WHERE id='default'",Map.of()));}

 @Transactional
 public Map<String,Object> savePlatform(UserPrincipal p,Map<String,Object> b){
  requireAdmin(p);ensurePlatform();
  MapSqlParameterSource q=params(b).addValue("id","default");
  jdbc.update("UPDATE platform_brand_settings SET display_name=:display_name,logo_url=:logo_url,icon_url=:icon_url,primary_color=:primary_color,secondary_color=:secondary_color,accent_color=:accent_color,background_color=:background_color,surface_color=:surface_color,text_color=:text_color,theme_mode=:theme_mode,powered_by_visible=:powered_by_visible WHERE id=:id",q);
  return platform(p);
 }

 private void ensureExists(String unit){jdbc.update("INSERT INTO brand_identities(id,business_unit_id,display_name) SELECT :id,:unit,b.name FROM business_units b WHERE b.id=:unit ON CONFLICT (business_unit_id) DO NOTHING",Map.of("id",UUID.randomUUID().toString(),"unit",unit));}
 private void ensurePlatform(){jdbc.update("INSERT INTO platform_brand_settings(id,display_name) VALUES('default','FitHub') ON CONFLICT(id) DO NOTHING",Map.of());}
 private Map<String,Object> one(String unit){return brandMap(jdbc.queryForMap("SELECT * FROM brand_identities WHERE business_unit_id=:unit",Map.of("unit",unit)));}
 private Map<String,Object> brandMap(Map<String,Object> r){Map<String,Object> m=new LinkedHashMap<>();m.put("id",r.get("id"));m.put("businessUnitId",r.get("business_unit_id"));m.put("displayName",r.get("display_name"));m.put("logoUrl",r.get("logo_url"));m.put("iconUrl",r.get("icon_url"));m.put("coverUrl",r.get("cover_url"));m.put("primaryColor",r.get("primary_color"));m.put("secondaryColor",r.get("secondary_color"));m.put("accentColor",r.get("accent_color"));m.put("backgroundColor",r.get("background_color"));m.put("surfaceColor",r.get("surface_color"));m.put("textColor",r.get("text_color"));m.put("mutedTextColor",r.get("muted_text_color"));m.put("themeMode",r.get("theme_mode"));m.put("radiusScale",r.get("radius_scale"));m.put("fontFamily",r.get("font_family"));m.put("poweredByVisible",r.get("powered_by_visible"));m.put("aiGenerated",r.get("ai_generated"));return m;}
 private Map<String,Object> platformMap(Map<String,Object> r){Map<String,Object> m=new LinkedHashMap<>();m.put("id",r.get("id"));m.put("displayName",r.get("display_name"));m.put("logoUrl",r.get("logo_url"));m.put("iconUrl",r.get("icon_url"));m.put("coverUrl",null);m.put("primaryColor",r.get("primary_color"));m.put("secondaryColor",r.get("secondary_color"));m.put("accentColor",r.get("accent_color"));m.put("backgroundColor",r.get("background_color"));m.put("surfaceColor",r.get("surface_color"));m.put("textColor",r.get("text_color"));m.put("mutedTextColor",r.get("text_color"));m.put("themeMode",r.get("theme_mode"));m.put("radiusScale","MEDIUM");m.put("fontFamily","Inter");m.put("poweredByVisible",r.get("powered_by_visible"));m.put("aiGenerated",false);return m;}
 private MapSqlParameterSource params(Map<String,Object> b){return new MapSqlParameterSource()
  .addValue("display_name",str(b,"displayName","FitHub")).addValue("logo_url",nullable(b.get("logoUrl"))).addValue("icon_url",nullable(b.get("iconUrl"))).addValue("cover_url",nullable(b.get("coverUrl")))
  .addValue("primary_color",cleanColor(str(b,"primaryColor","#0f766e"),"#0f766e")).addValue("secondary_color",cleanColor(str(b,"secondaryColor","#115e59"),"#115e59")).addValue("accent_color",cleanColor(str(b,"accentColor","#14b8a6"),"#14b8a6"))
  .addValue("background_color",cleanColor(str(b,"backgroundColor","#f8fafc"),"#f8fafc")).addValue("surface_color",cleanColor(str(b,"surfaceColor","#ffffff"),"#ffffff")).addValue("text_color",cleanColor(str(b,"textColor","#0f172a"),"#0f172a")).addValue("muted_text_color",cleanColor(str(b,"mutedTextColor","#64748b"),"#64748b"))
  .addValue("theme_mode",str(b,"themeMode","LIGHT")).addValue("radius_scale",str(b,"radiusScale","MEDIUM")).addValue("font_family",str(b,"fontFamily","Inter")).addValue("powered_by_visible",bool(b,"poweredByVisible",true)).addValue("ai_generated",bool(b,"aiGenerated",false));}
 private void requireAdmin(UserPrincipal p){if(!p.roles().contains("ADMIN"))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}
 private static String str(Map<String,Object>b,String k,String d){Object v=b.get(k);return v==null||v.toString().isBlank()?d:v.toString().trim();}
 private static Object nullable(Object v){return v==null||v.toString().isBlank()?null:v.toString().trim();}
 private static boolean bool(Map<String,Object>b,String k,boolean d){Object v=b.get(k);return v instanceof Boolean x?x:d;}
 private static String cleanColor(String v,String d){return v!=null&&v.matches("#[0-9a-fA-F]{6}")?v.toLowerCase(Locale.ROOT):d;}
 private static int[] hex(String h){return new int[]{Integer.parseInt(h.substring(1,3),16),Integer.parseInt(h.substring(3,5),16),Integer.parseInt(h.substring(5,7),16)};}
 private static double luminance(int[] c){return (.2126*c[0]+.7152*c[1]+.0722*c[2])/255d;}
 private static String toHex(int r,int g,int b){return String.format("#%02x%02x%02x",Math.max(0,Math.min(255,r)),Math.max(0,Math.min(255,g)),Math.max(0,Math.min(255,b)));}
}