package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import com.dev.quikkkk.core.exception.BusinessException;
import static com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS;

@Service
public class AIGenerationHistoryService {
 private final NamedParameterJdbcTemplate jdbc;
 public AIGenerationHistoryService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

 public List<Map<String,Object>> list(UserPrincipal p,int limit){
  int safeLimit=Math.max(1,Math.min(limit,100));
  return jdbc.queryForList(
    "SELECT id,generation_type,model,generated_by_ai,reviewed,applied_plan_id,created_date FROM ai_generation_records WHERE user_id=:uid ORDER BY created_date DESC LIMIT "+safeLimit,
    Map.of("uid",p.id()));
 }

 public Map<String,Object> review(UserPrincipal p,String id,boolean reviewed,String appliedPlanId){
  if(id==null||id.isBlank()) throw new BusinessException(FORBIDDEN_ACCESS);
  MapSqlParameterSource params=new MapSqlParameterSource()
    .addValue("id",id)
    .addValue("uid",p.id())
    .addValue("reviewed",reviewed)
    .addValue("plan",appliedPlanId==null||appliedPlanId.isBlank()?null:appliedPlanId.trim());
  int n=jdbc.update("""
    UPDATE ai_generation_records
    SET reviewed=:reviewed,applied_plan_id=:plan
    WHERE id=:id AND user_id=:uid
    """,params);
  if(n==0) throw new BusinessException(FORBIDDEN_ACCESS);
  return jdbc.queryForMap("""
    SELECT id,generation_type,model,generated_by_ai,reviewed,applied_plan_id,created_date
    FROM ai_generation_records WHERE id=:id AND user_id=:uid
    """,Map.of("id",id,"uid",p.id()));
 }
}
