package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ai_knowledge_documents")
@Getter @Setter
public class AiKnowledgeDocument extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="source_id", nullable=false)
    private AiKnowledgeSource source;
    @Column(nullable=false, length=300) private String title;
    @Column(name="document_type", nullable=false, length=30) private String documentType;
    @Column(length=200) private String chapter;
    @Column(length=300) private String section;
    @Column(name="page_start") private Integer pageStart;
    @Column(name="page_end") private Integer pageEnd;
    @Column(nullable=false, columnDefinition="TEXT") private String content;
    @Column(name="content_hash", nullable=false, length=128, unique=true) private String contentHash;
    @Column(nullable=false, length=20) private String language = "pt-BR";
    @Column(nullable=false, length=30) private String status = "ACTIVE";
}
