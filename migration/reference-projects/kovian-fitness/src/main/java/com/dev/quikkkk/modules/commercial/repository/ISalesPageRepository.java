package com.dev.quikkkk.modules.commercial.repository;

import com.dev.quikkkk.modules.commercial.entity.SalesPage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ISalesPageRepository extends JpaRepository<SalesPage,String> { Optional<SalesPage> findBySlugAndPublishedTrue(String slug); Optional<SalesPage> findByTrainerId(String trainerId); boolean existsBySlug(String slug); }
