package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.management.dto.ActiveRequest;
import com.dev.quikkkk.modules.management.dto.ContractResponse;
import com.dev.quikkkk.modules.management.dto.CreateContractRequest;

import java.util.List;

public interface ContractService {
    List<ContractResponse> getMine();
    ContractResponse getOne(String contractId);
    List<ContractResponse> getByClient(String clientId);
    ContractResponse create(String clientId, CreateContractRequest request);
    ContractResponse accept(String contractId);
    ContractResponse setActive(String contractId, ActiveRequest request);
}
