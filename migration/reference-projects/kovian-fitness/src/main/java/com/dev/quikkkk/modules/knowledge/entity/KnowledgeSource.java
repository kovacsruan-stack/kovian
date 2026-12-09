package com.dev.quikkkk.modules.knowledge.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="knowledge_sources", indexes=@Index(name="idx_knowledge_source_type",columnList="source_type"))
public class KnowledgeSource extends BaseEntity {
 @Column(nullable=false,length=200) private String title;
 @Column(name="source_type",nullable=false,length=60) private String sourceType;
 @Column(length=500) private String authors;
 @Column(name="publication_year") private Integer publicationYear;
 @Column(length=1000) private String publisher;
 @Column(name="external_url",length=2000) private String externalUrl;
 @Column(length=120) private String license;
 @Column(columnDefinition="TEXT") private String description;
 @Column(nullable=false) private boolean active=true;
 public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getSourceType(){return sourceType;} public void setSourceType(String v){sourceType=v;} public String getAuthors(){return authors;} public void setAuthors(String v){authors=v;} public Integer getPublicationYear(){return publicationYear;} public void setPublicationYear(Integer v){publicationYear=v;} public String getPublisher(){return publisher;} public void setPublisher(String v){publisher=v;} public String getExternalUrl(){return externalUrl;} public void setExternalUrl(String v){externalUrl=v;} public String getLicense(){return license;} public void setLicense(String v){license=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
}