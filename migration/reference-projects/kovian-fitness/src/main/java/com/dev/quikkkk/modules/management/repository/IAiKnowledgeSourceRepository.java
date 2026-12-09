package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.AiKnowledgeSource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IAiKnowledgeSourceRepository extends JpaRepository<AiKnowledgeSource,String> {
    List<AiKnowledgeSource> findByStatusOrderByNameAsc(String status);
}
