package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.ContractTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IContractTemplateRepository extends JpaRepository<ContractTemplate, String> {
    List<ContractTemplate> findAllByOrderByNameAsc();
    List<ContractTemplate> findAllByActiveTrueOrderByNameAsc();
}
