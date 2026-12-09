package com.dev.quikkkk.modules.knowledge.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal; import java.util.List;
public final class KnowledgeDtos {
 private KnowledgeDtos(){}
 public record SourceRequest(@NotBlank String title,@NotBlank String sourceType,Integer publicationYear,String authors,String publisher,String externalUrl,String license,String description){}
 public record DocumentRequest(@NotBlank String sourceId,@NotBlank String title,String documentType,String version,String contentHash,String abstractText,String supersedesDocumentId){}
 public record ChunkRequest(@NotBlank String documentId,@NotNull @Min(0) Integer chunkIndex,@NotBlank String content,Integer pageStart,Integer pageEnd,String concept,String evidenceLevel,String applicability,String limitations,String citationText){}
 public record RelationRequest(@NotBlank String fromChunkId,@NotBlank String toChunkId,@NotBlank String relationType,String rationale,@DecimalMin("0.0") @DecimalMax("1.0") BigDecimal confidence){}
 public record SourceResponse(String id,String title,String sourceType,String authors,Integer publicationYear,String publisher,String externalUrl,String license,String description,boolean active){}
 public record DocumentResponse(String id,String sourceId,String sourceTitle,String title,String documentType,String version,String contentHash,String abstractText,String status,String supersedesDocumentId,boolean active){}
 public record ChunkResponse(String id,String documentId,Integer chunkIndex,String content,Integer pageStart,Integer pageEnd,String concept,String evidenceLevel,String applicability,String limitations,String citationText,boolean active){}
 public record RelationResponse(String id,String fromChunkId,String toChunkId,String relationType,String rationale,String status,BigDecimal confidence){}
 public record GraphResponse(List<ChunkResponse> nodes,List<RelationResponse> edges,int depth){}
 public record GovernanceResponse(String id,String status,String message){}
}