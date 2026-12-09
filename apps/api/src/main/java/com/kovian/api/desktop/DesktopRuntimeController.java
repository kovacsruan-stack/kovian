package com.kovian.api.desktop;

import com.kovian.api.desktop.KovianAutoUpdateService.AutoUpdateDecisionResult;
import com.kovian.api.desktop.KovianAutoUpdateService.AutoUpdateStatusView;
import com.kovian.api.desktop.KovianAutoUpdateService.ReleaseManifestEvaluationRequest;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateEvaluationResult;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateHistoryEntry;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateUserDecisionRequest;
import com.kovian.api.desktop.WindowsDpapiCredentialVault.CredentialSlotStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exposes loopback-only runtime diagnostics, encrypted credential vault management,
 * and governed KOVIAN Auto Update controls for the private Windows desktop application.
 *
 * <p>Never exposes raw secret values.
 */
@RestController
@RequestMapping("/api/desktop/runtime")
public class DesktopRuntimeController {
    private final DesktopLocalAuthService desktopLocalAuthService;
    private final WindowsDpapiCredentialVault credentialVault;
    private final KovianAutoUpdateService autoUpdateService;
    private final String bindAddress;
    private final int serverPort;

    public DesktopRuntimeController(
        DesktopLocalAuthService desktopLocalAuthService,
        WindowsDpapiCredentialVault credentialVault,
        String bindAddress,
        int serverPort
    ) {
        this(desktopLocalAuthService, credentialVault, null, bindAddress, serverPort);
    }

    @Autowired
    public DesktopRuntimeController(
        DesktopLocalAuthService desktopLocalAuthService,
        WindowsDpapiCredentialVault credentialVault,
        KovianAutoUpdateService autoUpdateService,
        @Value("${server.address:127.0.0.1}") String bindAddress,
        @Value("${server.port:18741}") int serverPort
    ) {
        this.desktopLocalAuthService = desktopLocalAuthService;
        this.credentialVault = credentialVault;
        this.autoUpdateService = autoUpdateService;
        this.bindAddress = bindAddress;
        this.serverPort = serverPort;
    }

    @GetMapping("/status")
    public DesktopRuntimeStatus status() {
        long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;
        long pid = ProcessHandle.current().pid();
        return new DesktopRuntimeStatus(
            "private-windows-desktop",
            "tauri-v2",
            bindAddress,
            serverPort,
            "127.0.0.1".equals(bindAddress) || "localhost".equalsIgnoreCase(bindAddress),
            desktopLocalAuthService.isEnabled(),
            pid,
            uptimeSeconds,
            credentialVault.listStatuses()
        );
    }

    @GetMapping("/credentials")
    public List<CredentialSlotStatus> listCredentials() {
        return credentialVault.listStatuses();
    }

    @PutMapping("/credentials/{slot}")
    public CredentialSlotStatus storeCredential(
        @PathVariable String slot,
        @Valid @RequestBody StoreCredentialRequest request
    ) {
        try {
            return credentialVault.storeSecret(slot, request.secretValue());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @DeleteMapping("/credentials/{slot}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeCredential(@PathVariable String slot) {
        try {
            credentialVault.deleteSecret(slot);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/auto-update/status")
    public AutoUpdateStatusView autoUpdateStatus() {
        requireAutoUpdateService();
        return autoUpdateService.getStatus();
    }

    @PutMapping("/auto-update/channel")
    public AutoUpdateStatusView switchAutoUpdateChannel(@RequestBody Map<String, String> request) {
        requireAutoUpdateService();
        try {
            return autoUpdateService.switchChannel(request == null ? "STABLE" : request.get("channel"));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @PostMapping("/auto-update/check")
    public UpdateEvaluationResult evaluateReleaseManifest(@RequestBody ReleaseManifestEvaluationRequest request) {
        requireAutoUpdateService();
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Release manifest payload is required.");
        }
        return autoUpdateService.evaluateAndStageRelease(request);
    }

    @PostMapping("/auto-update/decision")
    public AutoUpdateDecisionResult applyAutoUpdateDecision(@RequestBody UpdateUserDecisionRequest request) {
        requireAutoUpdateService();
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Update decision payload is required.");
        }
        try {
            return autoUpdateService.applyUserDecision(request);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @PostMapping("/auto-update/confirm")
    public AutoUpdateDecisionResult confirmAutoUpdateInstallation(@RequestBody UpdateUserDecisionRequest request) {
        requireAutoUpdateService();
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Update confirmation payload is required.");
        }
        try {
            return autoUpdateService.confirmInstallation(request);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/auto-update/history")
    public List<UpdateHistoryEntry> listAutoUpdateHistory() {
        requireAutoUpdateService();
        return autoUpdateService.readHistory();
    }

    private void requireAutoUpdateService() {
        if (autoUpdateService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "KOVIAN Auto Update service is unavailable.");
        }
    }

    public record StoreCredentialRequest(
        @NotBlank @Size(min = 8, max = 4096) String secretValue
    ) {}

    public record DesktopRuntimeStatus(
        String edition,
        String desktopShell,
        String bindAddress,
        int port,
        boolean loopbackOnly,
        boolean localAuthEnabled,
        long processId,
        long uptimeSeconds,
        List<CredentialSlotStatus> credentialSlots
    ) {}
}
