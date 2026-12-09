package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ai_knowledge_sources")
@Getter @Setter
public class AiKnowledgeSource extends BaseEntity {
    @Column(nullable=false, length=200) private String name;
    @Column(name="source_type", nullable=false, length=30) private String sourceType;
    @Column(length=200) private String author;
    @Column(length=200) private String publisher;
    @Column(name="publication_year") private Integer publicationYear;
    @Column(length=100) private String edition;
    @Column(nullable=false, length=20) private String language = "pt-BR";
    @Column(name="external_url", length=1000) private String externalUrl;
    @Column(name="license_note", length=500) private String licenseNote;
    @Column(nullable=false, length=30) private String status = "ACTIVE";
}
