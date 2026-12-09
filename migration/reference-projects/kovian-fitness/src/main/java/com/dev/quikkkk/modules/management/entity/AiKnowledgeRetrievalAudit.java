package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name="ai_knowledge_retrieval_audits")
@Getter @Setter
public class AiKnowledgeRetrievalAudit extends BaseEntity {
    @Column(name="query_text", nullable=false, length=2000) private String queryText;
    @Column(name="client_id", length=36) private String clientId;
    @Column(name="actor_id", length=36) private String actorId;
    @Column(name="correlation_id", nullable=false, length=80) private String correlationId;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="chunk_id") private AiKnowledgeChunk chunk;
    @Column(name="rank_position") private Integer rankPosition;
    @Column(name="retrieval_method", nullable=false, length=40) private String retrievalMethod;
    private Double score;
    @Column(name="used_in_response", nullable=false) private boolean usedInResponse;
}
