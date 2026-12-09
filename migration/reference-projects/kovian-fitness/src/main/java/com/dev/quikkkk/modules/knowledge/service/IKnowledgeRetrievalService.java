package com.dev.quikkkk.modules.knowledge.service;

import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalRequest;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalResponse;

public interface IKnowledgeRetrievalService {
    RetrievalResponse retrieve(RetrievalRequest request);
}
