package com.dev.quikkkk.modules.knowledge.service;
import com.dev.quikkkk.core.dto.PageResponse; import com.dev.quikkkk.modules.knowledge.dto.KnowledgeDtos.*;
public interface IKnowledgeEngineService{
 SourceResponse createSource(SourceRequest r); PageResponse<SourceResponse> listSources(int page,int size);
 DocumentResponse createDocument(DocumentRequest r); PageResponse<DocumentResponse> listDocuments(String sourceId,int page,int size);
 ChunkResponse createChunk(ChunkRequest r); PageResponse<ChunkResponse> listChunks(String documentId,String concept,int page,int size); java.util.List<ChunkResponse> search(String query);
 RelationResponse createRelation(RelationRequest r); java.util.List<RelationResponse> relations(String chunkId); GraphResponse graph(String chunkId,int depth); GovernanceResponse approveDocument(String documentId); GovernanceResponse archiveDocument(String documentId);
}