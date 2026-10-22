package com.kovian.api.security;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exposes a minimal identity snapshot for the signed-in frontend.
 *
 * The bearer token is verified by the resource-server filter chain before this
 * controller runs. This endpoint intentionally does not infer tenant access
 * from user-controlled claims; tenant membership is checked by TenantAccessService.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthSessionController {
    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        if (jwt == null || safeClaim(jwt, "sub").isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated token is missing subject");
        }
        return Map.of(
            "authenticated", true,
            "subject", safeClaim(jwt, "sub"),
            "issuer", jwt.getIssuer() == null ? "" : jwt.getIssuer().toString(),
            "email", safeClaim(jwt, "email"),
            "emailVerified", Boolean.TRUE.equals(jwt.getClaim("email_verified")),
            "tokenRole", safeClaim(jwt, "role")
        );
    }

    private static String safeClaim(Jwt jwt, String name) {
        Object value = jwt.getClaims().get(name);
        return value instanceof String text ? text : "";
    }
}
