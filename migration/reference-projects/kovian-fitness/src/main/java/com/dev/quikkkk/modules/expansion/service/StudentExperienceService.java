package com.dev.quikkkk.modules.expansion.service;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.workout.dto.response.ClientWorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.dto.response.EffectiveWorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class StudentExperienceService {
 private final NamedParameterJdbcTemplate jdbc;
 private final TrainerClientAccessPolicy access;
 private final IClientWorkoutPlanService clientWorkoutPlanService;

 public StudentExperienceService(
   NamedParameterJdbcTemplate jdbc,
   TrainerClientAccessPolicy access,
   IClientWorkoutPlanService clientWorkoutPlanService){
  this.jdbc=jdbc;
  this.access=access;
  this.clientWorkoutPlanService=clientWorkoutPlanService;
 }

 @Transactional(readOnly=true)
 public Map<String,Object> me(UserPrincipal p){
  return snapshot(clientId(p));
 }

 @Transactional(readOnly=true)
 public Map<String,Object> home(UserPrincipal p){
  String client=clientId(p);
  Map<String,Object> snapshot=snapshot(client);
  Map<String,Object> today=new LinkedHashMap<>();
  today.put("checkin_done",snapshot.get("todayCheckin")!=null);
  today.put("workouts_completed",countTodayWorkouts(client));
  today.put("feedback_submitted",hasTodayFeedback(client));

  Map<String,Object> out=new LinkedHashMap<>();
  out.put("today",today);
  out.put("todayWorkout",todayWorkout());
  out.put("activeAssignments",snapshot.get("activeAssignments"));
  out.put("nextSessions",List.of());
  out.put("recentPerformance",snapshot.get("recentWorkoutLogs"));
  out.put("checkin",snapshot.get("todayCheckin"));
  out.put("gamification",snapshot.get("gamification"));
  Map<String,Object> streak = snapshot.get("streak") instanceof Map<?,?> raw ? new LinkedHashMap<>((Map<String,Object>) raw) : new LinkedHashMap<>();
  if(!streak.containsKey("current_streak") && streak.containsKey("current_streak_days")) streak.put("current_streak", streak.get("current_streak_days"));
  if(!streak.containsKey("best_streak") && streak.containsKey("best_streak_days")) streak.put("best_streak", streak.get("best_streak_days"));
  out.put("streak",streak);
  out.put("openAlerts",snapshot.get("alerts"));
  out.put("running",snapshot.get("activeAssignments"));
  return out;
 }

 /**
  * Resolves the next structural workout from the active assignment and returns
  * the effective prescription already used by the Workout Player.
  * No second prescription source is created here.
  */
 private Map<String,Object> todayWorkout(){
  List<ClientWorkoutPlanResponse> assignments=clientWorkoutPlanService.getMyActiveAssignments();
  if(assignments.isEmpty()) return Map.of("available",false);

  ClientWorkoutPlanResponse assignment=assignments.get(0);
  int sessionsPerWeek=Math.max(1,assignment.getWorkoutPlan().getSessionsPerWeek());
  int durationWeeks=Math.max(1,assignment.getWorkoutPlan().getDurationWeeks());
  int completed=Math.max(0,assignment.getCompletedWorkouts());
  int week=Math.min(durationWeeks,(completed/sessionsPerWeek)+1);
  int session=(completed%sessionsPerWeek)+1;

  List<EffectiveWorkoutPlanExerciseResponse> exercises=
    clientWorkoutPlanService.getAssignmentPrescription(assignment.getId(),week,session);

  Map<String,Object> out=new LinkedHashMap<>();
  out.put("available",!exercises.isEmpty());
  out.put("assignmentId",assignment.getId());
  out.put("workoutPlanId",assignment.getWorkoutPlan().getId());
  out.put("workoutPlanName",assignment.getWorkoutPlan().getName());
  out.put("week",week);
  out.put("session",session);
  out.put("completedWorkouts",completed);
  out.put("sessionsPerWeek",sessionsPerWeek);
  out.put("durationWeeks",durationWeeks);
  out.put("exerciseCount",exercises.size());
  out.put("exercises",exercises);
  return out;
 }

 @Transactional(readOnly=true)
 public Map<String,Object> client(UserPrincipal p,String clientId){
  if(!access.hasOperationalAccess(p.id(),clientId) && !isAdmin(p))
   throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  return snapshot(clientId);
 }

 private Map<String,Object> snapshot(String client){
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("client",one("""
   SELECT c.id,c.first_name,c.last_name,u.contact_email
   FROM client_profiles c
   JOIN users u ON u.id=c.user_id
   WHERE c.id=:id AND c.active=true
   """,Map.of("id",client)));

  out.put("activeAssignments",jdbc.queryForList("""
   SELECT cwp.id,cwp.status,cwp.start_date,cwp.end_date,cwp.completion_percentage,cwp.completed_workouts,cwp.total_workouts,
          wp.id workout_plan_id,wp.name workout_plan_name,wp.duration_weeks,wp.sessions_per_week
   FROM client_workout_plans cwp
   JOIN workout_plans wp ON wp.id=cwp.workout_plan_id
   WHERE cwp.client_id=:client AND cwp.status='ACTIVE'
   ORDER BY cwp.start_date DESC,cwp.id DESC
   """,Map.of("client",client)));

  out.put("todayCheckin",first("""
   SELECT *
   FROM client_checkins
   WHERE client_id=:client AND checkin_date=CURRENT_DATE
   """,Map.of("client",client)));

  out.put("checkinTrend",jdbc.queryForList("""
   SELECT checkin_date,mood,energy,sleep_quality,soreness,stress
   FROM client_checkins
   WHERE client_id=:client AND checkin_date>=CURRENT_DATE-30
   ORDER BY checkin_date DESC
   """,Map.of("client",client)));

  out.put("recentWorkoutLogs",jdbc.queryForList("""
   SELECT wl.id,wl.workout_date,wl.duration_minutes,wl.notes,e.name exercise_name
   FROM workout_logs wl
   JOIN exercises e ON e.id=wl.exercise_id
   JOIN client_workout_plans cwp ON cwp.id=wl.client_workout_plan_id
   WHERE cwp.client_id=:client
   ORDER BY wl.workout_date DESC,wl.id DESC
   LIMIT 10
   """,Map.of("client",client)));

  out.put("feedback",jdbc.queryForList("""
   SELECT id,rating,difficulty,energy,comment,created_date
   FROM workout_feedback
   WHERE client_id=:client
   ORDER BY created_date DESC,id DESC
   LIMIT 5
   """,Map.of("client",client)));

  out.put("goals",jdbc.queryForList("""
   SELECT *
   FROM goals
   WHERE client_id=:client AND status IN ('ACTIVE','IN_PROGRESS')
   ORDER BY created_date DESC,id DESC
   LIMIT 10
   """,Map.of("client",client)));

  out.put("alerts",jdbc.queryForList("""
   SELECT *
   FROM retention_alerts
   WHERE client_id=:client AND resolved=false
   ORDER BY CASE severity
      WHEN 'CRITICAL' THEN 4
      WHEN 'HIGH' THEN 3
      WHEN 'MEDIUM' THEN 2
      ELSE 1
   END DESC,score DESC NULLS LAST,created_date DESC
   LIMIT 10
   """,Map.of("client",client)));

  out.put("gamification",gamification(client));
  out.put("streak",first("SELECT * FROM client_streaks WHERE client_id=:client",Map.of("client",client)));
  return out;
 }

 private Map<String,Object> gamification(String client){
  Map<String,Object> account=first("SELECT * FROM gamification_accounts WHERE client_id=:client",Map.of("client",client));
  if(account!=null) return account;
  return Map.of("client_id",client,"points",0,"level",1,"current_streak_days",0,"best_streak_days",0);
 }

 private int countTodayWorkouts(String client){
  Integer count=jdbc.queryForObject("""
   SELECT COUNT(DISTINCT (wl.workout_date, wl.client_workout_plan_id))
   FROM workout_logs wl
   JOIN client_workout_plans cwp ON cwp.id=wl.client_workout_plan_id
   WHERE cwp.client_id=:client AND wl.workout_date=CURRENT_DATE
   """,Map.of("client",client),Integer.class);
  return count==null?0:count;
 }

 private boolean hasTodayFeedback(String client){
  Integer count=jdbc.queryForObject("""
   SELECT COUNT(*)
   FROM workout_feedback
   WHERE client_id=:client AND created_date::date=CURRENT_DATE
   """,Map.of("client",client),Integer.class);
  return count!=null && count>0;
 }

 private String clientId(UserPrincipal p){
  try{
   return jdbc.queryForObject(
    "SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",
    Map.of("uid",p.id()),String.class);
  }catch(Exception e){
   throw new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND);
  }
 }

 private boolean isAdmin(UserPrincipal p){
  return p.roles()!=null && p.roles().contains("ADMIN");
 }

 private Map<String,Object> one(String sql,Map<String,Object> params){
  try{return jdbc.queryForMap(sql,params);}
  catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 }

 private Map<String,Object> first(String sql,Map<String,Object> params){
  var rows=jdbc.queryForList(sql,params);
  return rows.isEmpty()?null:rows.get(0);
 }
}
