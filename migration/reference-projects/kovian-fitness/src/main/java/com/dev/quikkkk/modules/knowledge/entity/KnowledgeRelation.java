package com.dev.quikkkk.modules.knowledge.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="knowledge_relations",uniqueConstraints=@UniqueConstraint(name="uq_knowledge_relation",columnNames={"from_chunk_id","to_chunk_id","relation_type"}))
public class KnowledgeRelation extends BaseEntity {
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="from_chunk_id",nullable=false) private KnowledgeChunk fromChunk;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="to_chunk_id",nullable=false) private KnowledgeChunk toChunk;
 @Column(name="relation_type",nullable=false,length=60) private String relationType;
 @Column(length=1000) private String rationale;
 @Column(nullable=false,length=30) private String status="DRAFT";
 @Column(name="confidence",precision=5,scale=2) private java.math.BigDecimal confidence;
 public KnowledgeChunk getFromChunk(){return fromChunk;} public void setFromChunk(KnowledgeChunk v){fromChunk=v;} public KnowledgeChunk getToChunk(){return toChunk;} public void setToChunk(KnowledgeChunk v){toChunk=v;} public String getRelationType(){return relationType;} public void setRelationType(String v){relationType=v;} public String getRationale(){return rationale;} public void setRationale(String v){rationale=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;} public java.math.BigDecimal getConfidence(){return confidence;} public void setConfidence(java.math.BigDecimal v){confidence=v;}
}