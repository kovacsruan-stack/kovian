package com.dev.quikkkk.modules.forms.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class FormService {
    private final NamedParameterJdbcTemplate jdbc;
    private final BusinessUnitAccessPolicy businessUnitPolicy;
    private final ObjectMapper objectMapper;

    public FormService(NamedParameterJdbcTemplate jdbc, BusinessUnitAccessPolicy businessUnitPolicy, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.businessUnitPolicy = businessUnitPolicy;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> list(UserPrincipal principal) {
        String unit = businessUnitPolicy.resolve(principal);
        return jdbc.queryForList("""
            SELECT id,title,description,status,version,created_date,updated_date
            FROM forms
            WHERE business_unit_id=:unit
            ORDER BY updated_date DESC
            """, Map.of("unit", unit));
    }

    @Transactional
    public Map<String,Object> create(UserPrincipal principal, String title, String description, String schemaJson) {
        validate(title, schemaJson);
        String unit = businessUnitPolicy.resolve(principal);
        String id = UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO forms(id,business_unit_id,owner_user_id,title,description,status,schema_json,version)
            VALUES(:id,:unit,:owner,:title,:description,'DRAFT',:schema,1)
            """, new MapSqlParameterSource()
                .addValue("id",id).addValue("unit",unit).addValue("owner",principal.id())
                .addValue("title",title.trim()).addValue("description",description)
                .addValue("schema",schemaJson));
        return one(id, unit);
    }

    @Transactional
    public Map<String,Object> update(UserPrincipal principal, String id, String title, String description, String schemaJson) {
        validate(title, schemaJson);
        String unit = businessUnitPolicy.resolve(principal);
        ensureOwner(id, unit, principal);
        jdbc.update("""
            UPDATE forms SET title=:title,description=:description,schema_json=:schema,
                version=version+1,updated_date=CURRENT_TIMESTAMP
            WHERE id=:id AND business_unit_id=:unit AND owner_user_id=:owner
            """, Map.of("id",id,"unit",unit,"owner",principal.id(),"title",title.trim(),"description",description,"schema",schemaJson));
        return one(id, unit);
    }

    @Transactional
    public Map<String,Object> publish(UserPrincipal principal, String id) {
        String unit = businessUnitPolicy.resolve(principal);
        ensureOwner(id, unit, principal);
        jdbc.update("UPDATE forms SET status='PUBLISHED',updated_date=CURRENT_TIMESTAMP WHERE id=:id AND business_unit_id=:unit",
            Map.of("id",id,"unit",unit));
        return one(id, unit);
    }

    @Transactional
    public Map<String,Object> assign(UserPrincipal principal, String formId, String clientId, String dueDate) {
        String unit = businessUnitPolicy.resolve(principal);
        ensureOwner(formId, unit, principal);
        ensureClientInUnit(clientId, unit);
        String id = UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO form_assignments(id,form_id,client_id,due_date,status)
            SELECT :id,id,:client,CAST(:dueDate AS DATE),'PENDING'
            FROM forms WHERE id=:formId AND business_unit_id=:unit AND status='PUBLISHED'
            """, Map.of("id",id,"formId",formId,"client",clientId,"dueDate",dueDate,"unit",unit));
        return jdbc.queryForMap("SELECT * FROM form_assignments WHERE id=:id", Map.of("id",id));
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> assigned(UserPrincipal principal) {
        String clientId = clientId(principal);
        return jdbc.queryForList("""
            SELECT a.id assignment_id,a.form_id,f.title,f.description,f.schema_json,a.due_date,a.status
            FROM form_assignments a JOIN forms f ON f.id=a.form_id
            WHERE a.client_id=:client AND f.status='PUBLISHED' AND a.status IN ('PENDING','IN_PROGRESS')
            ORDER BY a.due_date NULLS LAST,a.assigned_date DESC
            """, Map.of("client",clientId));
    }

    @Transactional
    public Map<String,Object> submit(UserPrincipal principal, String formId, String assignmentId, String answersJson) {
        String client = clientId(principal);
        Map<String,Object> assignment = jdbc.queryForMap("""
            SELECT a.id,a.form_id,a.status FROM form_assignments a
            WHERE a.id=:assignment AND a.form_id=:form AND a.client_id=:client
            """, Map.of("assignment",assignmentId,"form",formId,"client",client));
        if ("COMPLETED".equals(String.valueOf(assignment.get("status")))) {
            throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        }
        validateAnswers(formId, answersJson);
        String id = UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO form_submissions(id,form_id,assignment_id,client_id,answers_json)
            VALUES(:id,:form,:assignment,:client,:answers)
            """, Map.of("id",id,"form",formId,"assignment",assignmentId,"client",client,"answers",answersJson));
        jdbc.update("UPDATE form_assignments SET status='COMPLETED',completed_date=CURRENT_TIMESTAMP WHERE id=:id",
            Map.of("id",assignmentId));
        return jdbc.queryForMap("SELECT * FROM form_submissions WHERE id=:id", Map.of("id",id));
    }

    private void validateAnswers(String formId, String answersJson) {
        if (answersJson == null || answersJson.isBlank()) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        try {
            Map<String,Object> form = jdbc.queryForMap("SELECT schema_json FROM forms WHERE id=:id AND status='PUBLISHED'", Map.of("id", formId));
            JsonNode schema = objectMapper.readTree(String.valueOf(form.get("schema_json")));
            JsonNode answers = objectMapper.readTree(answersJson);
            if (!answers.isObject() || !schema.path("sections").isArray()) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
            for (JsonNode section : schema.path("sections")) {
                for (JsonNode question : section.path("questions")) {
                    String id = question.path("id").asText();
                    if (question.path("required").asBoolean(false) && (!answers.has(id) || answers.get(id).isNull() || (answers.get(id).isTextual() && answers.get(id).asText().isBlank()))) {
                        throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
                    }
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        }
    }

    private void validate(String title, String schema) {
        if (title == null || title.isBlank() || title.length() > 180 || schema == null || schema.isBlank()) {
            throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        }
    }

    private void ensureOwner(String id, String unit, UserPrincipal p) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM forms WHERE id=:id AND business_unit_id=:unit AND owner_user_id=:owner
            """, Map.of("id",id,"unit",unit,"owner",p.id()), Integer.class);
        if (!Objects.equals(count,1)) throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
    }

    private void ensureClientInUnit(String clientId, String unit) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM client_profiles WHERE id=:client AND business_unit_id=:unit AND active=true",
            Map.of("client",clientId,"unit",unit),Integer.class);
        if (!Objects.equals(count,1)) throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
    }

    private String clientId(UserPrincipal p) {
        try {
            return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true", Map.of("uid",p.id()), String.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
        }
    }

    private Map<String,Object> one(String id, String unit) {
        try {
            return jdbc.queryForMap("SELECT id,title,description,status,version,schema_json,created_date,updated_date FROM forms WHERE id=:id AND business_unit_id=:unit",
                Map.of("id",id,"unit",unit));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
        }
    }
}
