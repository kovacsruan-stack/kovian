package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class TeamScaleOperationsService {
 private final NamedParameterJdbcTemplate jdbc;
 private final BusinessUnitAccessPolicy units;

 @Transactional(readOnly=true)
 public Map<String,Object> overview(UserPrincipal p){
  String owner=owner(p), unit=units.resolve(p);
  List<Map<String,Object>> workload=jdbc.queryForList("""
   SELECT m.id member_id,m.user_id,u.contact_email,r.role_name,m.commission_rate,
    COALESCE(cap.max_active_clients,30) max_active_clients,COALESCE(cap.max_sessions_week,40) max_sessions_week,
    (SELECT COUNT(*) FROM memberships ms WHERE ms.business_unit_id=:unit AND ms.trainer_id=(SELECT tp.id FROM trainer_profiles tp WHERE tp.user_id=m.user_id) AND ms.membership_status='ACTIVE') active_clients,
    (SELECT COUNT(*) FROM training_sessions s WHERE s.business_unit_id=:unit AND s.trainer_id=(SELECT tp.id FROM trainer_profiles tp WHERE tp.user_id=m.user_id) AND s.start_time>=CURRENT_TIMESTAMP AND s.start_time<CURRENT_TIMESTAMP+INTERVAL '7 days') sessions_next_7d,
    (SELECT COUNT(*) FROM team_service_queue q WHERE q.business_unit_id=:unit AND q.assigned_member_id=m.id AND q.status IN ('WAITING','ASSIGNED')) queue_items
   FROM team_members m JOIN users u ON u.id=m.user_id
   LEFT JOIN team_roles_permissions r ON r.id=m.role_id
   LEFT JOIN team_member_capacity cap ON cap.team_member_id=m.id
   WHERE m.owner_trainer_id=:owner AND m.business_unit_id=:unit AND m.active=true
   ORDER BY sessions_next_7d DESC,u.contact_email
   """,Map.of("owner",owner,"unit",unit));
  return Map.of("workload",workload,"queue",queue(p),"goals",goals(p),"delegations",delegations(p));
 }

 @Transactional
 public Map<String,Object> setCapacity(UserPrincipal p,String memberId,int maxClients,int maxSessions,int maxQueue){
  String unit=units.resolve(p); owner(p); memberInUnit(memberId,unit);
  if(maxClients<0||maxSessions<0||maxQueue<0)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  jdbc.update("""
   INSERT INTO team_member_capacity(id,team_member_id,max_active_clients,max_sessions_week,max_queue_items,updated_by)
   VALUES(:id,:member,:clients,:sessions,:queue,:actor)
   ON CONFLICT(team_member_id) DO UPDATE SET max_active_clients=:clients,max_sessions_week=:sessions,max_queue_items=:queue,updated_by=:actor
   """,Map.of("id",UUID.randomUUID().toString(),"member",memberId,"clients",maxClients,"sessions",maxSessions,"queue",maxQueue,"actor",p.id()));
  audit(p,"CAPACITY_UPDATED","TEAM_MEMBER",memberId,Map.of("maxActiveClients",maxClients,"maxSessionsWeek",maxSessions,"maxQueueItems",maxQueue));
  return jdbc.queryForMap("SELECT * FROM team_member_capacity WHERE team_member_id=:member",Map.of("member",memberId));
 }

 @Transactional
 public Map<String,Object> enqueue(UserPrincipal p,String clientId,String memberId,String type,int priority,String reason,String dueAt){
  String unit=units.resolve(p); owner(p); clientInUnit(clientId,unit); if(memberId!=null){memberInUnit(memberId,unit);ensureQueueCapacity(memberId);}
  if(priority<1||priority>5)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO team_service_queue(id,business_unit_id,client_id,assigned_member_id,queue_type,priority,status,reason,due_at,created_by,assigned_at)
   VALUES(:id,:unit,:client,:member,:type,:priority,:status,:reason,CAST(:dueAt AS timestamp),:actor,CASE WHEN :member IS NULL THEN NULL ELSE CURRENT_TIMESTAMP END)
   """,new MapSqlParameterSource().addValue("id",id).addValue("unit",unit).addValue("client",clientId).addValue("member",memberId).addValue("type",type==null||type.isBlank()?"ATTENTION":type).addValue("priority",priority).addValue("status",memberId==null?"WAITING":"ASSIGNED").addValue("reason",reason).addValue("dueAt",dueAt).addValue("actor",p.id()));
  Map<String,Object> details=new LinkedHashMap<>();details.put("clientId",clientId);details.put("memberId",memberId);audit(p,"QUEUE_CREATED","QUEUE",id,details);
  return oneQueue(id,unit);
 }

 @Transactional
 public Map<String,Object> assignQueue(UserPrincipal p,String queueId,String memberId){
  String unit=units.resolve(p); owner(p); memberInUnit(memberId,unit); ensureQueueCapacity(memberId);
  int n=jdbc.update("UPDATE team_service_queue SET assigned_member_id=:member,status='ASSIGNED',assigned_at=CURRENT_TIMESTAMP WHERE id=:id AND business_unit_id=:unit AND status IN ('WAITING','ASSIGNED')",Map.of("id",queueId,"unit",unit,"member",memberId));
  if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  audit(p,"QUEUE_ASSIGNED","QUEUE",queueId,Map.of("memberId",memberId)); return oneQueue(queueId,unit);
 }

 @Transactional
 public Map<String,Object> resolveQueue(UserPrincipal p,String queueId){
  String unit=units.resolve(p); owner(p);
  int n=jdbc.update("UPDATE team_service_queue SET status='RESOLVED',resolved_at=CURRENT_TIMESTAMP WHERE id=:id AND business_unit_id=:unit AND status IN ('WAITING','ASSIGNED')",Map.of("id",queueId,"unit",unit));
  if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  audit(p,"QUEUE_RESOLVED","QUEUE",queueId,Map.of()); return oneQueue(queueId,unit);
 }

 @Transactional
 public Map<String,Object> delegate(UserPrincipal p,String fromMember,String toMember,String permission,String startsAt,String endsAt,String reason){
  String unit=units.resolve(p); owner(p); memberInUnit(fromMember,unit);memberInUnit(toMember,unit);
  if(permission==null||permission.isBlank()||permission.length()>100||fromMember.equals(toMember))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  jdbc.update("INSERT INTO team_delegations(id,business_unit_id,delegator_member_id,delegate_member_id,permission_key,starts_at,ends_at,reason,created_by) VALUES(:id,:unit,:from,:to,:permission,CAST(:start AS timestamp),CAST(:end AS timestamp),:reason,:actor)",
   new MapSqlParameterSource().addValue("id",id).addValue("unit",unit).addValue("from",fromMember).addValue("to",toMember).addValue("permission",permission.trim()).addValue("start",startsAt).addValue("end",endsAt).addValue("reason",reason).addValue("actor",p.id()));
  audit(p,"DELEGATION_CREATED","DELEGATION",id,Map.of("fromMemberId",fromMember,"toMemberId",toMember,"permission",permission));
  return one("SELECT * FROM team_delegations WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public void revokeDelegation(UserPrincipal p,String id){String unit=units.resolve(p);owner(p);int n=jdbc.update("UPDATE team_delegations SET active=false WHERE id=:id AND business_unit_id=:unit",Map.of("id",id,"unit",unit));if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);audit(p,"DELEGATION_REVOKED","DELEGATION",id,Map.of());}

 @Transactional
 public Map<String,Object> createGoal(UserPrincipal p,String memberId,String metric,BigDecimal target,String start,String end){
  String unit=units.resolve(p);owner(p);memberInUnit(memberId,unit);
  if(target==null||target.signum()<0||metric==null||metric.isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  jdbc.update("INSERT INTO team_performance_goals(id,business_unit_id,team_member_id,metric_key,target_value,period_start,period_end,created_by) VALUES(:id,:unit,:member,:metric,:target,CAST(:start AS date),CAST(:end AS date),:actor)",
   new MapSqlParameterSource().addValue("id",id).addValue("unit",unit).addValue("member",memberId).addValue("metric",metric.trim()).addValue("target",target).addValue("start",start).addValue("end",end).addValue("actor",p.id()));
  audit(p,"GOAL_CREATED","GOAL",id,Map.of("memberId",memberId,"metric",metric));
  return one("SELECT * FROM team_performance_goals WHERE id=:id",Map.of("id",id));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> goals(UserPrincipal p){
  String unit=units.resolve(p); owner(p);
  return jdbc.queryForList("""
   SELECT g.*,u.contact_email,
    CASE g.metric_key
      WHEN 'COMPLETED_SESSIONS' THEN (SELECT COUNT(*) FROM training_sessions s WHERE s.business_unit_id=g.business_unit_id AND s.trainer_id=(SELECT tp.id FROM trainer_profiles tp WHERE tp.user_id=tm.user_id) AND s.status='COMPLETED' AND s.start_time::date BETWEEN g.period_start AND g.period_end)
      WHEN 'ACTIVE_CLIENTS' THEN (SELECT COUNT(*) FROM memberships m WHERE m.business_unit_id=g.business_unit_id AND m.trainer_id=(SELECT tp.id FROM trainer_profiles tp WHERE tp.user_id=tm.user_id) AND m.membership_status='ACTIVE')
      WHEN 'COMMISSION_ACCRUED' THEN (SELECT COALESCE(SUM(c.amount),0) FROM team_commission_entries c WHERE c.team_member_id=tm.id AND c.created_date::date BETWEEN g.period_start AND g.period_end)
      ELSE 0 END current_value
   FROM team_performance_goals g JOIN team_members tm ON tm.id=g.team_member_id JOIN users u ON u.id=tm.user_id
   WHERE g.business_unit_id=:unit AND g.active=true ORDER BY g.period_end DESC
   """,Map.of("unit",unit));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> queue(UserPrincipal p){
  String unit=units.resolve(p); owner(p);
  return jdbc.queryForList("SELECT q.*,u.contact_email,tm.user_id assigned_user_id FROM team_service_queue q JOIN client_profiles cp ON cp.id=q.client_id JOIN users u ON u.id=cp.user_id LEFT JOIN team_members tm ON tm.id=q.assigned_member_id WHERE q.business_unit_id=:unit AND q.status IN ('WAITING','ASSIGNED') ORDER BY q.priority ASC,q.due_at NULLS LAST,q.created_date",Map.of("unit",unit));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> delegations(UserPrincipal p){
  String unit=units.resolve(p);owner(p);
  return jdbc.queryForList("SELECT d.*,fu.user_id delegator_user_id,tu.user_id delegate_user_id FROM team_delegations d JOIN team_members fm ON fm.id=d.delegator_member_id JOIN team_members tm ON tm.id=d.delegate_member_id JOIN users fu ON fu.id=fm.user_id JOIN users tu ON tu.id=tm.user_id WHERE d.business_unit_id=:unit AND d.active=true AND (d.ends_at IS NULL OR d.ends_at>CURRENT_TIMESTAMP) ORDER BY d.starts_at DESC",Map.of("unit",unit));
 }

 @Transactional(readOnly=true) public List<Map<String,Object>> audit(UserPrincipal p,int limit){String unit=units.resolve(p);owner(p);int safe=Math.max(1,Math.min(limit,200));return jdbc.queryForList("SELECT id,actor_user_id actorUserId,action,resource_type resourceType,resource_id resourceId,details,created_date createdDate FROM team_admin_audit WHERE business_unit_id=:unit ORDER BY created_date DESC LIMIT "+safe,Map.of("unit",unit));}
 public boolean hasDelegatedPermission(UserPrincipal p,String permission){
  if(p==null||permission==null||permission.isBlank())return false;
  try{
   String unit=units.resolve(p);
   return Boolean.TRUE.equals(jdbc.queryForObject("""
    SELECT EXISTS(
      SELECT 1
      FROM team_delegations d
      JOIN team_members tm ON tm.id=d.delegate_member_id
      WHERE tm.user_id=:uid
        AND tm.business_unit_id=:unit
        AND tm.active=true
        AND d.business_unit_id=:unit
        AND d.active=true
        AND d.permission_key=:permission
        AND d.starts_at<=CURRENT_TIMESTAMP
        AND (d.ends_at IS NULL OR d.ends_at>=CURRENT_TIMESTAMP)
    )
   """,Map.of("uid",p.id(),"unit",unit,"permission",permission.trim()),Boolean.class));
  }catch(Exception e){return false;}
 }

 private Map<String,Object> oneQueue(String id,String unit){return one("SELECT * FROM team_service_queue WHERE id=:id AND business_unit_id=:unit",Map.of("id",id,"unit",unit));}
 private String owner(UserPrincipal p){try{return jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private void memberInUnit(String id,String unit){if(id==null||jdbc.queryForObject("SELECT COUNT(*) FROM team_members WHERE id=:id AND business_unit_id=:unit AND active=true",Map.of("id",id,"unit",unit),Integer.class)==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 private void ensureQueueCapacity(String memberId){
  Integer max=jdbc.queryForObject("SELECT max_queue_items FROM team_member_capacity WHERE team_member_id=:member",Map.of("member",memberId),Integer.class);
  Integer current=jdbc.queryForObject("SELECT COUNT(*) FROM team_service_queue WHERE assigned_member_id=:member AND status IN ('WAITING','ASSIGNED')",Map.of("member",memberId),Integer.class);
  if(max!=null&&current!=null&&current>=max)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
 }
 private void clientInUnit(String id,String unit){if(id==null||jdbc.queryForObject("SELECT COUNT(*) FROM client_profiles WHERE id=:id AND business_unit_id=:unit AND active=true",Map.of("id",id,"unit",unit),Integer.class)==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 private void audit(UserPrincipal p,String action,String type,String id,Map<String,Object>details){jdbc.update("INSERT INTO team_admin_audit(id,business_unit_id,actor_user_id,action,resource_type,resource_id,details) VALUES(:id,:unit,:actor,:action,:type,:resource,CAST(:details AS jsonb))",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("unit",units.resolve(p)).addValue("actor",p.id()).addValue("action",action).addValue("type",type).addValue("resource",id).addValue("details",toJson(details)));}
 private Map<String,Object> one(String sql,Map<String,Object> params){try{return jdbc.queryForMap(sql,params);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private String toJson(Map<String,Object> m){try{return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(m);}catch(Exception e){return "{}";}}
}