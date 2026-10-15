package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantAccessService.WorkspaceMembership;
import java.util.List;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class CurrentUserController {
    private final TenantAccessService tenantAccess;

    public CurrentUserController(TenantAccessService tenantAccess) {
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/workspaces")
    public List<WorkspaceMembership> workspaces(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication) {
        return tenantAccess.listActiveMemberships(authentication);
    }
}
