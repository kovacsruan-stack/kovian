package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class DigitalCommerceService {
 private final NamedParameterJdbcTemplate jdbc;
 public DigitalCommerceService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 @Transactional(readOnly=true)
 public List<Map<String,Object>> catalog(int page,int size){
  int limit=Math.min(Math.max(size,1),50),offset=Math.max(page,0)*limit;
  return jdbc.queryForList("""
   SELECT p.*,t.id AS trainer_id
   FROM digital_products p JOIN trainer_profiles t ON t.id=p.trainer_id
   WHERE p.active=true
   ORDER BY p.created_date DESC,p.id DESC LIMIT :limit OFFSET :offset
   """,Map.of("limit",limit,"offset",offset));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> myPurchases(UserPrincipal p,int page,int size){
  int limit=Math.min(Math.max(size,1),100),offset=Math.max(page,0)*limit;
  return jdbc.queryForList("""
   SELECT pp.*,dp.name AS product_name,dp.price
   FROM product_purchases pp JOIN digital_products dp ON dp.id=pp.product_id
   WHERE pp.buyer_user_id=:uid ORDER BY pp.created_date DESC,pp.id DESC
   LIMIT :limit OFFSET :offset
   """,new MapSqlParameterSource().addValue("uid",p.id()).addValue("limit",limit).addValue("offset",offset));
 }

 @Transactional
 public Map<String,Object> createPurchase(UserPrincipal p,String productId,String paymentId){
  Map<String,Object> product=one("""
   SELECT id,price FROM digital_products WHERE id=:id AND active=true
   """,Map.of("id",productId));
  String id=UUID.randomUUID().toString();
  try{
   jdbc.update("""
    INSERT INTO product_purchases(id,product_id,buyer_user_id,payment_id,status)
    VALUES(:id,:product,:uid,:payment,'PENDING')
    """,new MapSqlParameterSource().addValue("id",id).addValue("product",productId)
      .addValue("uid",p.id()).addValue("payment",paymentId));
  }catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
  return one("SELECT * FROM product_purchases WHERE id=:id",Map.of("id",id));
 }

 private Map<String,Object> one(String sql,Map<String,Object> p){
  try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
