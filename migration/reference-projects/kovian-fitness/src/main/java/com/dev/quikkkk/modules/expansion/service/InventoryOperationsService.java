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
public class InventoryOperationsService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy unitPolicy;
 public InventoryOperationsService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional
 public List<Map<String,Object>> products(UserPrincipal p){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  return jdbc.queryForList("SELECT * FROM inventory_products WHERE trainer_id=:trainer AND business_unit_id=:unit ORDER BY active DESC,name,id",Map.of("trainer",trainer,"unit",unit));
 }
 @Transactional public Map<String,Object> createProduct(UserPrincipal p,String name,String sku,Integer minimum,BigDecimal price){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  if(name==null||name.isBlank()||minimum==null||minimum<0||price==null||price.signum()<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  jdbc.update("INSERT INTO inventory_products(id,trainer_id,business_unit_id,name,sku,quantity,minimum_quantity,unit_price,active) VALUES(:id,:trainer,:unit,:name,:sku,0,:minimum,:price,true)",new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("unit",unit).addValue("name",name.trim()).addValue("sku",sku).addValue("minimum",minimum).addValue("price",price));
  return one("SELECT * FROM inventory_products WHERE id=:id",Map.of("id",id));
 }
 @Transactional public Map<String,Object> updateProduct(UserPrincipal p,String productId,String name,String sku,Integer minimum,BigDecimal price,Boolean active){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  one("SELECT id FROM inventory_products WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",productId,"trainer",trainer,"unit",unit));
  if(name==null||name.isBlank()||minimum==null||minimum<0||price==null||price.signum()<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  jdbc.update("UPDATE inventory_products SET name=:name,sku=:sku,minimum_quantity=:minimum,unit_price=:price,active=COALESCE(:active,active) WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",new MapSqlParameterSource().addValue("name",name.trim()).addValue("sku",sku).addValue("minimum",minimum).addValue("price",price).addValue("active",active).addValue("id",productId).addValue("trainer",trainer).addValue("unit",unit));
  return one("SELECT * FROM inventory_products WHERE id=:id",Map.of("id",productId));
 }
 public Map<String,Object> move(UserPrincipal p,String productId,int quantity,String type,String referenceId){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  if(quantity==0||type==null||type.isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String movement=type.trim().toUpperCase(Locale.ROOT);
  if(!Set.of("IN","OUT","ADJUSTMENT").contains(movement))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  Map<String,Object> product=one("""
    SELECT * FROM inventory_products WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit FOR UPDATE
    """,Map.of("id",productId,"trainer",trainer,"unit",unit));
  int current=((Number)product.get("quantity")).intValue();
  int delta=signedDelta(movement,quantity);
  long next=(long)current+delta;
  if(next<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  jdbc.update("UPDATE inventory_products SET quantity=:quantity WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",
    Map.of("quantity",next,"id",productId,"trainer",trainer,"unit",unit));
  String id=UUID.randomUUID().toString();
  jdbc.update("""
    INSERT INTO inventory_movements(id,product_id,quantity,movement_type,reference_id,trainer_id)
    VALUES(:id,:product,:quantity,:type,:reference,:trainer)
    """,new MapSqlParameterSource().addValue("id",id).addValue("product",productId).addValue("trainer",trainer)
      .addValue("quantity",delta).addValue("type",movement).addValue("reference",referenceId));
  return one("SELECT * FROM inventory_products WHERE id=:id",Map.of("id",productId));
 }

 @Transactional(readOnly=true)
 public Map<String,Object> dashboard(UserPrincipal p){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("products",jdbc.queryForObject("SELECT COUNT(*) FROM inventory_products WHERE trainer_id=:trainer AND business_unit_id=:unit AND active=true",Map.of("trainer",trainer,"unit",unit),Long.class));
  out.put("stockValue",jdbc.queryForObject("SELECT COALESCE(SUM(quantity*unit_price),0) FROM inventory_products WHERE trainer_id=:trainer AND business_unit_id=:unit AND active=true",Map.of("trainer",trainer,"unit",unit),BigDecimal.class));
  out.put("lowStock",jdbc.queryForList("""
    SELECT * FROM inventory_products
    WHERE trainer_id=:trainer AND business_unit_id=:unit AND active=true AND quantity<=minimum_quantity
    ORDER BY quantity,minimum_quantity DESC,name
    """,Map.of("trainer",trainer,"unit",unit)));
  out.put("recentMovements",jdbc.queryForList("""
    SELECT m.*,p.name AS product_name
    FROM inventory_movements m JOIN inventory_products p ON p.id=m.product_id
    WHERE p.trainer_id=:trainer AND p.business_unit_id=:unit
    ORDER BY m.created_date DESC,m.id DESC LIMIT 50
    """,Map.of("trainer",trainer,"unit",unit)));
  return out;
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> movements(UserPrincipal p,String productId,int page,int size){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);int limit=Math.min(Math.max(size,1),100),offset=Math.max(page,0)*limit;
  one("SELECT id FROM inventory_products WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",productId,"trainer",trainer,"unit",unit));
  return jdbc.queryForList("""
    SELECT * FROM inventory_movements m JOIN inventory_products p ON p.id=m.product_id WHERE m.product_id=:product AND p.business_unit_id=:unit
    ORDER BY created_date DESC,id DESC LIMIT :limit OFFSET :offset
    """,new MapSqlParameterSource().addValue("product",productId).addValue("unit",unit).addValue("limit",limit).addValue("offset",offset));
 }

 private int signedDelta(String type,int quantity){
  if(type.equals("IN")){if(quantity<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);return quantity;}
  if(type.equals("OUT")){if(quantity<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);return -quantity;}
  return quantity;
 }
 private String trainerId(UserPrincipal p,String unit){
  try{return jdbc.queryForObject("SELECT COALESCE((SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true LIMIT 1),(SELECT owner_trainer_id FROM team_members WHERE user_id=:uid AND business_unit_id=:unit AND active=true LIMIT 1))",Map.of("uid",p.id(),"unit",unit),String.class);}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
 private Map<String,Object> one(String sql,Map<String,Object> p){
  try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
