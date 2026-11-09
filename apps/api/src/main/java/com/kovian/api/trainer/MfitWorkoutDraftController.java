package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Local MFIT workout draft API. External provider writes remain disabled until homologation. */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/trainer/mfit/workouts")
public class MfitWorkoutDraftController {
    private final MfitWorkoutDraftService drafts;

    public MfitWorkoutDraftController(MfitWorkoutDraftService drafts) {
        this.drafts = drafts;
    }

    @PostMapping("/drafts")
    public MfitWorkoutDraftService.DraftView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestBody DraftRequest request) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required.");
        return drafts.create(authentication, tenantSlug, request.clientName(), request.plan());
    }

    @GetMapping("/drafts/{draftId}")
    public MfitWorkoutDraftService.DraftView get(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID draftId) {
        return drafts.get(authentication, tenantSlug, draftId);
    }

    @PatchMapping("/drafts/{draftId}")
    public MfitWorkoutDraftService.DraftView update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID draftId,
            @RequestBody DraftRequest request) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required.");
        return drafts.update(authentication, tenantSlug, draftId, request.clientName(), request.plan());
    }

    @PostMapping("/drafts/{draftId}/validate")
    public MfitWorkoutDraftService.ValidationResult validate(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID draftId) {
        return drafts.validate(authentication, tenantSlug, draftId);
    }

    public record DraftRequest(String clientName, JsonNode plan) {}
}
