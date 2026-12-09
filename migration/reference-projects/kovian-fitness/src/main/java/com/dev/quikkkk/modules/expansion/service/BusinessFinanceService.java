package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class BusinessFinanceService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy unitPolicy;
 public BusinessFinanceService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional(readOnly=true)
 public Map<String,Object> summary(UserPrincipal p,LocalDate from,LocalDate to){
   String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); validatePeriod(from,to);
   var params=new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit).addValue("from",from).addValue("to",to);
   Map<String,Object> out=new LinkedHashMap<>();
   out.put("receivables",jdbc.queryForObject("""
     SELECT COALESCE(SUM(amount),0) FROM payments
     WHERE payment_status='PAID' AND paid_at::date BETWEEN :from AND :to
       AND membership_id IN (SELECT id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)
     """,params,BigDecimal.class));
   out.put("platformCosts",jdbc.queryForObject("""
     SELECT COALESCE(SUM(pp.amount),0) FROM platform_payments pp
     JOIN platform_subscriptions ps ON ps.id=pp.subscription_id
     WHERE pp.status='PAID' AND ps.user_id=(SELECT user_id FROM trainer_profiles WHERE id=:trainer)
       AND pp.billing_period_start::date<=:to AND pp.billing_period_end::date>=:from
     """,params,BigDecimal.class));
   out.put("expenses",jdbc.queryForObject("""
     SELECT COALESCE(SUM(amount),0) FROM business_expenses
     WHERE trainer_id=:trainer AND business_unit_id=:unit AND status='PAID' AND paid_at::date BETWEEN :from AND :to
     """,params,BigDecimal.class));
   out.put("pendingExpenses",jdbc.queryForObject("""
     SELECT COALESCE(SUM(amount),0) FROM business_expenses
     WHERE trainer_id=:trainer AND business_unit_id=:unit AND status='PENDING' AND (due_date IS NULL OR due_date<=:to)
     """,params,BigDecimal.class));
   out.put("netCash",number(out.get("receivables")).subtract(number(out.get("expenses"))).subtract(number(out.get("platformCosts"))));
   out.put("dre",dre(params));
   return out;
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> cashFlow(UserPrincipal p,LocalDate from,LocalDate to){
   String unit=unitPolicy.resolve(p);String trainer=trainerId(p,unit);validatePeriod(from,to);
   return jdbc.queryForList("""
     SELECT day, SUM(inflow) inflow, SUM(outflow) outflow, SUM(inflow-outflow) net
     FROM (
       SELECT paid_at::date day, amount inflow, 0 outflow FROM payments
       WHERE payment_status='PAID' AND paid_at::date BETWEEN :from AND :to
       AND membership_id IN (SELECT id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)
       UNION ALL
       SELECT paid_at::date day, 0 inflow, amount outflow FROM business_expenses
       WHERE trainer_id=:trainer AND business_unit_id=:unit AND status='PAID' AND paid_at::date BETWEEN :from AND :to
       UNION ALL
       SELECT pp.paid_at::date day, 0 inflow, pp.amount outflow FROM platform_payments pp
       JOIN platform_subscriptions ps ON ps.id=pp.subscription_id
       WHERE pp.status='PAID' AND ps.user_id=(SELECT user_id FROM trainer_profiles WHERE id=:trainer)
         AND pp.paid_at::date BETWEEN :from AND :to
     ) x GROUP BY day ORDER BY day
     """,new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit).addValue("from",from).addValue("to",to));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> accountsPayable(UserPrincipal p,int page,int size){
   String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);int limit=Math.min(Math.max(size,1),100),offset=Math.max(page,0)*limit;
   return jdbc.queryForList("""
     SELECT * FROM business_expenses
     WHERE trainer_id=:trainer AND business_unit_id=:unit AND status='PENDING'
     ORDER BY due_date NULLS LAST,created_date,id LIMIT :limit OFFSET :offset
     """,new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit).addValue("limit",limit).addValue("offset",offset));
 }

 @Transactional
 public Map<String,Object> createExpense(UserPrincipal p,String description,String category,BigDecimal amount,LocalDate dueDate){
   String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
   if(description==null||description.isBlank()||description.trim().length()>255||category==null||category.isBlank()||category.trim().length()>100||amount==null||amount.signum()<=0) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
   String id=UUID.randomUUID().toString();
   jdbc.update("INSERT INTO business_expenses(id,trainer_id,business_unit_id,description,category,amount,due_date,status) VALUES(:id,:trainer,:unit,:description,:category,:amount,:due,'PENDING')",new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("unit",unit).addValue("description",description.trim()).addValue("category",category.trim()).addValue("amount",amount).addValue("due",dueDate));
   return one("SELECT * FROM business_expenses WHERE id=:id",Map.of("id",id));
 }

 public Map<String,Object> payExpense(UserPrincipal p,String id){
   String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
   int n=jdbc.update("""
     UPDATE business_expenses SET status='PAID',paid_at=COALESCE(paid_at,CURRENT_TIMESTAMP)
     WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit AND status='PENDING'
     """,Map.of("id",id,"trainer",trainer,"unit",unit));
   if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
   return one("SELECT * FROM business_expenses WHERE id=:id",Map.of("id",id));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> dre(UserPrincipal p,LocalDate from,LocalDate to){
   String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);validatePeriod(from,to);
   return dre(new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit).addValue("from",from).addValue("to",to));
 }

 private List<Map<String,Object>> dre(MapSqlParameterSource params){
   return jdbc.queryForList("""
    SELECT category, SUM(value) value FROM (
      SELECT 'RECEITA_SERVICOS' category,amount value FROM payments
       WHERE payment_status='PAID' AND paid_at::date BETWEEN :from AND :to
       AND membership_id IN (SELECT id FROM memberships WHERE trainer_id=:trainer AND business_unit_id=:unit)
      UNION ALL
      SELECT 'DESPESAS_'||category category,-amount value FROM business_expenses
       WHERE trainer_id=:trainer AND business_unit_id=:unit AND status='PAID' AND paid_at::date BETWEEN :from AND :to
      UNION ALL
      SELECT 'CUSTO_PLATAFORMA' category,-pp.amount value FROM platform_payments pp
       JOIN platform_subscriptions ps ON ps.id=pp.subscription_id
       WHERE pp.status='PAID' AND ps.user_id=(SELECT user_id FROM trainer_profiles WHERE id=:trainer)
         AND pp.billing_period_start::date<=:to AND pp.billing_period_end::date>=:from
    ) x GROUP BY category ORDER BY category
    """,params);
 }

 private BigDecimal number(Object x){return x instanceof BigDecimal b?b:BigDecimal.ZERO;}
 private void validatePeriod(LocalDate from,LocalDate to){
   if(from==null||to==null||to.isBefore(from)||from.plusDays(366).isBefore(to))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
 }
 private String trainerId(UserPrincipal p,String unit){
   try{return jdbc.queryForObject("SELECT COALESCE((SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true LIMIT 1),(SELECT owner_trainer_id FROM team_members WHERE user_id=:uid AND business_unit_id=:unit AND active=true LIMIT 1))",Map.of("uid",p.id(),"unit",unit),String.class);}
   catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
 private Map<String,Object> one(String sql,Map<String,Object> params){
   try{return jdbc.queryForMap(sql,params);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }
}
