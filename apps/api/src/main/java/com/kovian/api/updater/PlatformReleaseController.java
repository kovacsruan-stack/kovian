package com.kovian.api.updater;

import com.kovian.api.updater.UpdateCenterModels.*;
import jakarta.validation.Valid;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Platform Administrator Controller for managing the KOVIAN release lifecycle.
 */
@RestController
@RequestMapping("/api/platform/releases")
public class PlatformReleaseController {
    private static final Logger log = LoggerFactory.getLogger(PlatformReleaseController.class);

    private final ReleaseManagerService releaseManager;

    @Autowired
    public PlatformReleaseController(ReleaseManagerService releaseManager) {
        this.releaseManager = releaseManager;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UUID createDraft(@Valid @RequestBody CreateReleaseDraftRequest request) {
        return releaseManager.createDraft(request);
    }

    @PostMapping("/{id}/components")
    @ResponseStatus(HttpStatus.CREATED)
    public void attachComponent(@PathVariable UUID id, @Valid @RequestBody AttachComponentRequest request) {
        releaseManager.attachComponent(id, request);
    }

    @PostMapping("/{id}/submit-for-review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void submitForReview(@PathVariable UUID id) {
        releaseManager.submitForReview(id);
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approveRelease(@PathVariable UUID id, java.security.Principal principal) {
        String approver = principal == null ? null : principal.getName();
        releaseManager.approveRelease(id, approver);
    }
    @PostMapping("/{id}/publish")
    public ReleaseManifestDto publishRelease(
        @PathVariable UUID id,
        @Valid @RequestBody PublishReleaseRequest request
    ) {
        return releaseManager.publishRelease(id, request);
    }

    @PostMapping("/{id}/suspend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void suspendRelease(@PathVariable UUID id, @RequestParam(defaultValue = "Administrative suspension") String reason) {
        releaseManager.suspendRelease(id, reason);
    }

    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdrawRelease(@PathVariable UUID id, @RequestParam(defaultValue = "Administrative withdrawal") String reason) {
        releaseManager.withdrawRelease(id, reason);
    }
}
