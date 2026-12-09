package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.modules.ai.security.KoviDomainIdentityVerifier;
import com.dev.quikkkk.modules.ai.service.AIAActionRegistryService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/internal/kovi")
public class KoviFitnessActionCatalogController {
    private static final String TOOL_NAME = "fitness.get_action_catalog";

    private final AIAActionRegistryService actions;
    private final KoviDomainIdentityVerifier verifier;
    private final ObjectMapper mapper;

    public KoviFitnessActionCatalogController(
            AIAActionRegistryService actions,
            @Value("${app.kovi.domain-federation-secret:}") String secret,
            StringRedisTemplate redis,
            ObjectMapper mapper) {
        this.actions = actions;
        this.verifier = new KoviDomainIdentityVerifier(secret, redis);
        this.mapper = mapper;
    }

    @PostMapping("/students/{clientId}/actions/catalog")
    public Map<String,Object> catalog(
            @PathVariable String clientId,
            @RequestBody Map<String,Object> body) {
        var identity = readIdentity(body);
        authorize(identity, clientId, body);
        var result = new LinkedHashMap<String,Object>(actions.federatedCatalog(clientId));
        result.put("readOnly", true);
        result.put("contractVersion", "1.1");
        result.put("tool", TOOL_NAME);
        return result;
    }

    @PostMapping("/actions/catalog")
    public Map<String,Object> catalogWorkspace(@RequestBody Map<String,Object> body) {
        var identity = readIdentity(body);
        authorizeWorkspace(identity);
        return Map.of(
                "source", "kovian-fitness",
                "workspaceId", identity.workspaceId(),
                "tool", TOOL_NAME,
                "capabilities", List.of("student_actions", "recommendations", "progress", "assessments", "knowledge")
        );
    }

    @PostMapping("/capabilities")
    public Map<String,Object> capabilities(@RequestBody Map<String,Object> body) {
        var identity = readIdentity(body);
        authorizeWorkspace(identity);
        return Map.of(
                "source", "kovian-fitness",
                "domain", "fitness",
                "capabilities", List.of("fitness.get_student_context", TOOL_NAME, "fitness.read"),
                "mutations", List.of("fitness.recommendation.execute", "fitness.action.execute")
        );
    }


    @GetMapping("/capabilities")
    public Map<String,Object> capabilitiesGet() {
        throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED, "Use POST /api/v1/internal/kovi/capabilities with a signed KOVI domain identity.");
    }

    private KoviDomainIdentityVerifier.Identity readIdentity(Map<String,Object> body) {
        if (body == null || body.get("identity") == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "KOVI domain identity is required.");
        }
        try {
            return mapper.convertValue(body.get("identity"), KoviDomainIdentityVerifier.Identity.class);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid KOVI domain identity.");
        }
    }

    private void authorizeWorkspace(KoviDomainIdentityVerifier.Identity identity) {
        if (!verifier.verify(identity)
                || !"kovian-fitness".equals(identity.service())
                || !"fitness".equals(identity.domain())
                || identity.allowedTools() == null
                || !identity.allowedTools().contains(TOOL_NAME)
                || identity.permissions() == null
                || !identity.permissions().contains("fitness.read")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "KOVI identity is not authorized for the Fitness capability catalog.");
        }
    }

    private void authorize(KoviDomainIdentityVerifier.Identity identity, String clientId, Map<String,Object> body) {
        if (!verifier.verify(identity)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired KOVI identity.");
        }
        boolean valid = "kovian-fitness".equals(identity.service())
                && "fitness".equals(identity.domain())
                && identity.allowedTools() != null
                && identity.allowedTools().contains(TOOL_NAME)
                && identity.permissions() != null
                && identity.permissions().contains("fitness.read")
                && clientId.equals(String.valueOf(body.get("studentId")))
                && body.get("workspaceId") != null
                && identity.workspaceId().equals(String.valueOf(body.get("workspaceId")))
                && body.get("userId") != null
                && identity.userId().equals(String.valueOf(body.get("userId")));
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "KOVI identity is not authorized for the Fitness action catalog.");
        }
    }
}
