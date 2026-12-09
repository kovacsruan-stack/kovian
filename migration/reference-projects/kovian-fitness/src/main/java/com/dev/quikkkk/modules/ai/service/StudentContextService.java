package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Service
public class StudentContextService {
    private final NamedParameterJdbcTemplate jdbc;
    private final TrainerClientAccessPolicy access;
    private final KnowledgeSafetyService safety;

    public StudentContextService(NamedParameterJdbcTemplate jdbc, TrainerClientAccessPolicy access, KnowledgeSafetyService safety){
        this.jdbc=jdbc; this.access=access; this.safety=safety;
    }

    @Transactional(readOnly=true)
    public Map<String,Object> build(UserPrincipal principal,String clientId){
        assertAccess(clientId,principal);
        MapSqlParameterSource p=new MapSqlParameterSource().addValue("clientId",clientId);
        Map<String,Object> client=jdbc.queryForMap("""
            SELECT id,first_name,last_name,birth_date,height,weight,client_gender,minor,active
            FROM client_profiles WHERE id=:clientId
            """,p);
        LocalDate birth=(LocalDate)client.get("birth_date");
        Integer age=birth==null?null:Period.between(birth,LocalDate.now()).getYears();

        Map<String,Object> out=new LinkedHashMap<>();
        Map<String,Object> student=new LinkedHashMap<>();
        student.put("id",client.get("id"));
        student.put("name",(Objects.toString(client.get("first_name"),"")+" "+Objects.toString(client.get("last_name"),"")).trim());
        student.put("age",age);
        student.put("gender",client.get("client_gender"));
        student.put("minor",Boolean.TRUE.equals(client.get("minor")));
        student.put("heightCm",client.get("height"));
        student.put("weightKg",client.get("weight"));
        student.put("active",client.get("active"));
        out.put("student",student);
        out.put("goals",jdbc.queryForList("""
            SELECT id,title,description,goal_type,start_value,target_value,current_value,unit,start_date,target_date,status,progress_percentage,notes
            FROM goals WHERE client_id=:clientId ORDER BY CASE status WHEN 'ACTIVE' THEN 0 ELSE 1 END,start_date DESC LIMIT 20
            """,p));
        out.put("latestAssessment",singleOrNull("""
            SELECT id,assessment_date,assessment_type,protocol_name,height_cm,weight_kg,body_fat_percentage,muscle_mass_kg,
                   flexibility_score,resistance_score,strength_score,posture_notes,posture_front_notes,posture_side_notes,
                   posture_back_notes,neuromotor_test_name,neuromotor_result,neuromotor_notes,anamnesis_notes,parq_cleared,notes
            FROM fitness_assessments WHERE client_id=:clientId ORDER BY assessment_date DESC,id DESC LIMIT 1
            """,p));
        out.put("assessmentHistory",jdbc.queryForList("""
            SELECT assessment_date,assessment_type,protocol_name,height_cm,weight_kg,body_fat_percentage,muscle_mass_kg,
                   flexibility_score,resistance_score,strength_score,neuromotor_test_name,neuromotor_result,parq_cleared
            FROM fitness_assessments WHERE client_id=:clientId ORDER BY assessment_date DESC,id DESC LIMIT 10
            """,p));
        out.put("measurements",jdbc.queryForList("""
            SELECT measurement_date,weight,body_fat_percentage,muscle_mass,bmi,bmr,body_water_percentage,bone_mass,visceral_fat_level,notes
            FROM body_measurements WHERE client_id=:clientId ORDER BY measurement_date DESC,id DESC LIMIT 12
            """,p));
        out.put("nutrition",jdbc.queryForList("""
            SELECT plan_date,total_calories,target_calories,target_protein,target_carbs,target_fats,notes
            FROM meal_plans WHERE client_id=:clientId ORDER BY plan_date DESC,id DESC LIMIT 14
            """,p));
        out.put("checkins",jdbc.queryForList("""
            SELECT checkin_date,energy,sleep_quality,stress,soreness,notes
            FROM client_checkins WHERE client_id=:clientId
            ORDER BY checkin_date DESC,id DESC LIMIT 14
            """,p));

        out.put("activeAssignments",jdbc.queryForList("""
            SELECT cwp.id,cwp.status,cwp.assigned_date,cwp.start_date,cwp.end_date,
                   cwp.completion_percentage,wp.id workout_plan_id,wp.name workout_plan_name,
                   wp.duration_weeks,wp.sessions_per_week
            FROM client_workout_plans cwp
            JOIN workout_plans wp ON wp.id=cwp.workout_plan_id
            WHERE cwp.client_id=:clientId AND cwp.status IN ('ASSIGNED','IN_PROGRESS')
            ORDER BY cwp.assigned_date DESC
            LIMIT 10
            """,p));

        out.put("executionHistory",jdbc.queryForList("""
            SELECT wes.id, wes.client_workout_plan_id assignment_id,
                   wes.week_number,wes.session_number,wes.status,
                   wes.started_at,wes.completed_at,wes.elapsed_seconds,
                   wes.feedback_rating,wes.feedback_note,
                   COUNT(DISTINCT wl.id) logs,
                   COUNT(DISTINCT wls.id) sets,
                   COALESCE(SUM(wls.weight_used*wls.reps_completed),0) volume,
                   COALESCE(AVG(wls.rpe),0) average_rpe
            FROM workout_execution_sessions wes
            LEFT JOIN workout_logs wl ON wl.execution_session_id=wes.id
            LEFT JOIN workout_log_sets wls ON wls.workout_log_id=wl.id
            JOIN client_workout_plans cwp ON cwp.id=wes.client_workout_plan_id
            WHERE cwp.client_id=:clientId
              AND wes.status='COMPLETED'
              AND wes.completed_at>=CURRENT_TIMESTAMP-INTERVAL '180 days'
            GROUP BY wes.id
            ORDER BY wes.completed_at DESC
            LIMIT 50
            """,p));

        out.put("training",jdbc.queryForList("""
            SELECT wl.workout_date,e.id exercise_id,e.name exercise_name,
                   COUNT(s.id) sets_count,COALESCE(SUM(s.weight_used*s.reps_completed),0) volume,
                   COALESCE(AVG(s.rpe),0) avg_rpe,COALESCE(AVG(s.rir),0) avg_rir
            FROM workout_logs wl JOIN exercises e ON e.id=wl.exercise_id
            LEFT JOIN workout_log_sets s ON s.workout_log_id=wl.id
            WHERE wl.created_by=(SELECT user_id FROM client_profiles WHERE id=:clientId)
              AND wl.workout_date>=CURRENT_TIMESTAMP-INTERVAL '90 days'
            GROUP BY wl.workout_date,e.id,e.name ORDER BY wl.workout_date DESC LIMIT 100
            """,p));
        out.put("feedback",jdbc.queryForList("""
            SELECT rating,difficulty,energy,comment,created_date
            FROM workout_feedbacks WHERE client_id=:clientId ORDER BY created_date DESC LIMIT 20
            """,p));
        out.put("safetyRules", safety.evaluate(null, null, age));
        out.put("safetySignals",jdbc.queryForList("""
            SELECT alert_type,severity,score,reason,created_date
            FROM retention_alerts WHERE client_id=:clientId AND resolved=false
            ORDER BY CASE severity WHEN 'CRITICAL' THEN 4 WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END DESC,score DESC NULLS LAST
            LIMIT 20
            """,p));
        return out;
    }

    private Map<String,Object> singleOrNull(String sql,MapSqlParameterSource p){
        List<Map<String,Object>> rows=jdbc.queryForList(sql,p);
        return rows.isEmpty()?null:rows.get(0);
    }

    private void assertAccess(String clientId, UserPrincipal principal){
        if(principal==null) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
        if(principal.roles().contains("ADMIN")) return;
        String current=principal.id();
        if(principal.roles().contains("TRAINER") && access.hasOperationalAccess(current,clientId)) return;
        if(current!=null && jdbc.queryForObject("SELECT COUNT(*) FROM client_profiles WHERE id=:clientId AND user_id=:userId",Map.of("clientId",clientId,"userId",current),Integer.class)>0)return;
        throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
    }
}