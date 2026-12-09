package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.ai.service.KnowledgeSafetyService;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai/safety")
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class AISafetyAuditController {
    private final KnowledgeSafetyService safety;
    private final TrainerClientAccessPolicy access;

    public AISafetyAuditController(
            KnowledgeSafetyService safety,
            TrainerClientAccessPolicy access
    ) {
        this.safety = safety;
        this.access = access;
    }

    @GetMapping("/audit")
    public ResponseEntity<List<Map<String, Object>>> audit(
            @RequestParam(required = false) String clientId,
            @RequestParam(required = false) String decisionType,
            @RequestParam(defaultValue = "50") int limit
    ) {
        assertAccess(clientId);
        return ResponseEntity.ok(safety.auditHistory(clientId, decisionType, limit));
    }

    private void assertAccess(String clientId) {
        if (SecurityUtils.isAdmin()) {
            return;
        }

        if (clientId == null || clientId.isBlank()) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
        }

        if (SecurityUtils.isTrainer()
                && access.hasOperationalAccess(SecurityUtils.getCurrentUserId(), clientId)) {
            return;
        }

        throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
    }
}
