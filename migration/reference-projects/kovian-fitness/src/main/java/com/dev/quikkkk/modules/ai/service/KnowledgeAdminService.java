package com.dev.quikkkk.modules.ai.service;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class KnowledgeAdminService {
    private final NamedParameterJdbcTemplate jdbc;
    public KnowledgeAdminService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}

    public Map<String,Object> createSource(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_sources(id,name,source_type,authors,publication_year,publisher,url,license,description) VALUES(:id,:name,:type,:authors,:year,:publisher,:url,:license,:description)", params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_sources WHERE id=:id",Map.of("id",id));
    }
    public Map<String,Object> createDocument(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_documents(id,source_id,title,document_type,version_label,language,summary) VALUES(:id,:sourceId,:title,:documentType,:versionLabel,:language,:summary)", params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_documents WHERE id=:id",Map.of("id",id));
    }
    public Map<String,Object> createConcept(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_concepts(id,name,concept_type,description,synonyms) VALUES(:id,:name,:type,:description,:synonyms)",params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_concepts WHERE id=:id",Map.of("id",id));
    }
    public Map<String,Object> createChunk(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_chunks(id,document_id,title,content,keywords,evidence_level,population,context,limitations,citation) VALUES(:id,:documentId,:title,:content,:keywords,:evidenceLevel,:population,:context,:limitations,:citation)",params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_chunks WHERE id=:id",Map.of("id",id));
    }
    public Map<String,Object> createCitation(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_citations(id,chunk_id,citation_label,locator,quote_allowed,source_url) VALUES(:id,:chunkId,:citationLabel,:locator,:quoteAllowed,:sourceUrl)", params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_citations WHERE id=:id",Map.of("id",id));
    }
    public Map<String,Object> createEvidence(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_evidence(id,chunk_id,evidence_type,evidence_level,confidence,population,context,outcome,limitations) VALUES(:id,:chunkId,:evidenceType,:evidenceLevel,:confidence,:population,:context,:outcome,:limitations)", params(id,input));
        return jdbc.queryForMap("SELECT * FROM knowledge_evidence WHERE id=:id",Map.of("id",id));
    }
    public void createRelationship(Map<String,Object> input){
        jdbc.update("INSERT INTO knowledge_relationships(id,source_concept_id,target_concept_id,relationship_type,strength,evidence_id,notes) VALUES(:id,:sourceConceptId,:targetConceptId,:relationshipType,:strength,:evidenceId,:notes) ON CONFLICT(source_concept_id,target_concept_id,relationship_type) DO UPDATE SET strength=EXCLUDED.strength,evidence_id=EXCLUDED.evidence_id,notes=EXCLUDED.notes", params(UUID.randomUUID(),input));
    }
    public void linkConcept(UUID chunkId,UUID conceptId){
        jdbc.update("INSERT INTO knowledge_chunk_concepts(chunk_id,concept_id) VALUES(:chunk,:concept) ON CONFLICT DO NOTHING", Map.of("chunk",chunkId,"concept",conceptId));
    }
    public void addApplicability(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_applicability(id,chunk_id,population_type,age_min,age_max,goal,sport,condition,context,inclusion_rule,exclusion_rule) VALUES(:id,:chunkId,:populationType,:ageMin,:ageMax,:goal,:sport,:condition,:context,:inclusionRule,:exclusionRule)",params(id,input));
    }
    public void addRestriction(Map<String,Object> input){
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO knowledge_restrictions(id,chunk_id,restriction_type,severity,condition,rule,referral_required) VALUES(:id,:chunkId,:type,:severity,:condition,:rule,:referral)",params(id,input));
    }
    public List<Map<String,Object>> sources(){return jdbc.queryForList("SELECT id,name,source_type,authors,publication_year,publisher,url,license,active FROM knowledge_sources ORDER BY publication_year DESC NULLS LAST,name",Map.of());}
    public List<Map<String,Object>> concepts(){return jdbc.queryForList("SELECT id,name,concept_type,description,synonyms,active FROM knowledge_concepts ORDER BY concept_type,name",Map.of());}
    private MapSqlParameterSource params(UUID id,Map<String,Object> i){
        return new MapSqlParameterSource()
            .addValue("id",id).addValue("name",i.get("name")).addValue("type",i.get("type"))
            .addValue("authors",i.get("authors")).addValue("year",i.get("year"))
            .addValue("publisher",i.get("publisher")).addValue("url",i.get("url"))
            .addValue("license",i.get("license")).addValue("description",i.get("description"))
            .addValue("documentId",i.get("documentId")).addValue("sourceId",i.get("sourceId")).addValue("title",i.get("title"))
            .addValue("documentType",i.get("documentType")).addValue("versionLabel",i.get("versionLabel")).addValue("language",i.getOrDefault("language","pt-BR")).addValue("summary",i.get("summary"))
            .addValue("content",i.get("content")).addValue("keywords",i.get("keywords"))
            .addValue("evidenceLevel",i.get("evidenceLevel")).addValue("population",i.get("population"))
            .addValue("context",i.get("context")).addValue("limitations",i.get("limitations"))
            .addValue("citation",i.get("citation")).addValue("chunkId",i.get("chunkId"))
            .addValue("populationType",i.get("populationType")).addValue("ageMin",i.get("ageMin"))
            .addValue("ageMax",i.get("ageMax")).addValue("goal",i.get("goal")).addValue("sport",i.get("sport"))
            .addValue("condition",i.get("condition")).addValue("inclusionRule",i.get("inclusionRule"))
            .addValue("citationLabel",i.get("citationLabel")).addValue("locator",i.get("locator")).addValue("quoteAllowed",Boolean.TRUE.equals(i.get("quoteAllowed"))).addValue("sourceUrl",i.get("sourceUrl"))
            .addValue("evidenceType",i.get("evidenceType")).addValue("confidence",i.get("confidence")).addValue("outcome",i.get("outcome"))
            .addValue("sourceConceptId",i.get("sourceConceptId")).addValue("targetConceptId",i.get("targetConceptId")).addValue("relationshipType",i.get("relationshipType")).addValue("strength",i.get("strength")).addValue("evidenceId",i.get("evidenceId")).addValue("notes",i.get("notes"))
            .addValue("exclusionRule",i.get("exclusionRule")).addValue("severity",i.get("severity"))
            .addValue("rule",i.get("rule")).addValue("referral",Boolean.TRUE.equals(i.get("referral")));
    }
}