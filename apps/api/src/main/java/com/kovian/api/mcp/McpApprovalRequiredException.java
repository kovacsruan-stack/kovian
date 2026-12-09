package com.kovian.api.mcp;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class McpApprovalRequiredException extends ResponseStatusException {
    private final McpApprovalRequestRecord approvalRequest;

    public McpApprovalRequiredException(McpApprovalRequestRecord approvalRequest) {
        super(
            HttpStatus.PRECONDITION_REQUIRED,
            "Operação com ferramenta '" + approvalRequest.toolName() + "' (risco: " + approvalRequest.riskLevel() + ") requer aprovação humana prévia. Solicitação criada com id: " + approvalRequest.id()
        );
        this.approvalRequest = approvalRequest;
    }

    public McpApprovalRequestRecord getApprovalRequest() {
        return approvalRequest;
    }
}
