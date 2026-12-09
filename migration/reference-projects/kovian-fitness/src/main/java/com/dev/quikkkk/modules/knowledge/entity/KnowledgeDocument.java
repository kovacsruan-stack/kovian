package com.dev.quikkkk.modules.knowledge.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="knowledge_documents",indexes={@Index(name="idx_knowledge_document_source",columnList="source_id"),@Index(name="idx_knowledge_document_status",columnList="status")})
public class KnowledgeDocument extends BaseEntity {
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="source_id",nullable=false) private KnowledgeSource source;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="supersedes_document_id") private KnowledgeDocument supersedesDocument;
 @Column(nullable=false,length=300) private String title;
 @Column(name="document_type",length=80) private String documentType;
 @Column(length=120) private String version;
 @Column(name="content_hash",length=128) private String contentHash;
 @Column(columnDefinition="TEXT") private String abstractText;
 @Column(nullable=false,length=30) private String status="DRAFT";
 @Column(nullable=false) private boolean active=true;
 public KnowledgeSource getSource(){return source;} public void setSource(KnowledgeSource v){source=v;} public KnowledgeDocument getSupersedesDocument(){return supersedesDocument;} public void setSupersedesDocument(KnowledgeDocument v){supersedesDocument=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getDocumentType(){return documentType;} public void setDocumentType(String v){documentType=v;} public String getVersion(){return version;} public void setVersion(String v){version=v;} public String getContentHash(){return contentHash;} public void setContentHash(String v){contentHash=v;} public String getAbstractText(){return abstractText;} public void setAbstractText(String v){abstractText=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
}