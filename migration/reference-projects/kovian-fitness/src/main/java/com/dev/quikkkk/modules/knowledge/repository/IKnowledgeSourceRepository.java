package com.dev.quikkkk.modules.knowledge.repository;
import com.dev.quikkkk.modules.knowledge.entity.KnowledgeSource;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface IKnowledgeSourceRepository extends JpaRepository<KnowledgeSource,String>{ Page<KnowledgeSource> findByActiveTrue(Pageable pageable); boolean existsByTitleIgnoreCaseAndPublicationYear(String title,Integer publicationYear); }