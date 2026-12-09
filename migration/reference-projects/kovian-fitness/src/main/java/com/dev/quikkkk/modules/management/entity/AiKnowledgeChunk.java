package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ai_knowledge_chunks", uniqueConstraints = @UniqueConstraint(name="uq_ai_knowledge_chunk", columnNames={"document_id","chunk_index"}))
@Getter @Setter
public class AiKnowledgeChunk extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="document_id", nullable=false)
    private AiKnowledgeDocument document;
    @Column(name="chunk_index", nullable=false) private int chunkIndex;
    @Column(nullable=false, columnDefinition="TEXT") private String content;
    @Column(name="content_hash", nullable=false, length=128, unique=true) private String contentHash;
    @Column(name="page_number") private Integer pageNumber;
    @Column(length=300) private String section;
    @Column(name="embedding_json", columnDefinition="TEXT") private String embeddingJson;
    @Column(name="embedding_model", length=120) private String embeddingModel;
    @Column(name="token_count") private Integer tokenCount;
    @Column(nullable=false, length=30) private String status = "ACTIVE";
}
