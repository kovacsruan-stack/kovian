package com.dev.quikkkk.modules.knowledge.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="knowledge_chunks",indexes={@Index(name="idx_knowledge_chunk_document",columnList="document_id"),@Index(name="idx_knowledge_chunk_concept",columnList="concept")})
public class KnowledgeChunk extends BaseEntity {
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="document_id",nullable=false) private KnowledgeDocument document;
 @Column(name="chunk_index",nullable=false) private Integer chunkIndex;
 @Column(nullable=false,columnDefinition="TEXT") private String content;
 @Column(name="page_start") private Integer pageStart;
 @Column(name="page_end") private Integer pageEnd;
 @Column(name="concept",length=200) private String concept;
 @Column(name="evidence_level",length=40) private String evidenceLevel;
 @Column(name="applicability",columnDefinition="TEXT") private String applicability;
 @Column(columnDefinition="TEXT") private String limitations;
 @Column(name="citation_text",length=1000) private String citationText;
 @Column(nullable=false) private boolean active=true;
 public KnowledgeDocument getDocument(){return document;} public void setDocument(KnowledgeDocument v){document=v;} public Integer getChunkIndex(){return chunkIndex;} public void setChunkIndex(Integer v){chunkIndex=v;} public String getContent(){return content;} public void setContent(String v){content=v;} public Integer getPageStart(){return pageStart;} public void setPageStart(Integer v){pageStart=v;} public Integer getPageEnd(){return pageEnd;} public void setPageEnd(Integer v){pageEnd=v;} public String getConcept(){return concept;} public void setConcept(String v){concept=v;} public String getEvidenceLevel(){return evidenceLevel;} public void setEvidenceLevel(String v){evidenceLevel=v;} public String getApplicability(){return applicability;} public void setApplicability(String v){applicability=v;} public String getLimitations(){return limitations;} public void setLimitations(String v){limitations=v;} public String getCitationText(){return citationText;} public void setCitationText(String v){citationText=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
}