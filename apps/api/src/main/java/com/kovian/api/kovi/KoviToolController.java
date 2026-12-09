package com.kovian.api.kovi;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Tenant-scoped, approval-gated entry point for KOVI's governed tools. */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/kovi")
@com.kovian.api.tenant.TenantScoped
public class KoviToolController {
    private static final Set<String> REQUEST_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");
    private static final Set<String> APPROVER_ROLES = Set.of("OWNER", "ADMIN");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final ObjectMapper mapper;

    public KoviToolController(JdbcTemplate jdbc, TenantAccessService tenantAccess, ObjectMapper mapper) {
        this.jdbc = jdbc; this.tenantAccess = tenantAccess; this.mapper = mapper;
    }

    @GetMapping("/tools")
    public List<ToolDefinition> tools(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
                                      @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, REQUEST_ROLES, "An active workspace membership is required");
        return List.of(new ToolDefinition("customer.create", "Criar cliente", "MEDIUM", "WRITE",
            "Cria um cliente somente após aprovação explícita de outro proprietário ou administrador.",
            List.of("fullName", "email", "phone", "notes")));
    }

    @PostMapping("/tools/customer.create/runs")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ToolRunView requestCustomerCreate(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @Valid @RequestBody CreateCustomerToolRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, REQUEST_ROLES, "Your role cannot request KOVI operations");
        String key = request.idempotencyKey().trim();
        if (key.isEmpty() || key.length() > 120) throw badRequest("idempotencyKey must contain 1 to 120 characters");
        String name = request.arguments().fullName().trim();
        if (name.isEmpty()) throw badRequest("fullName is required");
        Map<String,Object> args = new java.util.LinkedHashMap<>();
        args.put("fullName", name); args.put("email", blankToNull(request.arguments().email()));
        args.put("phone", blankToNull(request.arguments().phone())); args.put("notes", blankToNull(request.arguments().notes()));
        String json = serialize(args); String hash = sha256(json);
        List<ToolRunView> prior = findRun(tenant.tenantId(), key);
        if (!prior.isEmpty()) return idempotentReplay(tenant.tenantId(), tenant.membershipId(), hash, prior.get(0));
        // Serialize new submissions within one tenant so queue/rate limits remain effective under concurrency.
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, tenant.tenantId());
        prior = findRun(tenant.tenantId(), key);
        if (!prior.isEmpty()) return idempotentReplay(tenant.tenantId(), tenant.membershipId(), hash, prior.get(0));
        Integer recentRequests = jdbc.queryForObject("""
            SELECT count(*) FROM kovi_tool_runs
             WHERE tenant_id = ? AND requested_by_membership_id = ?
               AND created_at >= now() - interval '1 hour'
            """, Integer.class, tenant.tenantId(), tenant.membershipId());
        if (recentRequests != null && recentRequests >= 20) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "KOVI operation request limit reached; try again later");
        }
        Integer pendingTenantRuns = jdbc.queryForObject("""
            SELECT count(*) FROM kovi_tool_runs WHERE tenant_id = ? AND status = 'PENDING_APPROVAL'
            """, Integer.class, tenant.tenantId());
        if (pendingTenantRuns != null && pendingTenantRuns >= 100) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Workspace approval queue is full");
        }
        UUID id = UUID.randomUUID();
        int inserted = jdbc.update("""
            INSERT INTO kovi_tool_runs
                (id, tenant_id, requested_by_membership_id, tool_key, idempotency_key, request_hash, arguments)
            VALUES (?, ?, ?, 'customer.create', ?, ?, CAST(? AS jsonb))
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, id, tenant.tenantId(), tenant.membershipId(), key, hash, json);
        if (inserted == 0) {
            List<ToolRunView> raced = findRun(tenant.tenantId(), key);
            if (!raced.isEmpty()) return idempotentReplay(tenant.tenantId(), tenant.membershipId(), hash, raced.get(0));
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Could not safely resolve the idempotency key");
        }
        audit(tenant, "KOVI_TOOL_APPROVAL_REQUESTED", id, "customer.create");
        return findRun(tenant.tenantId(), id).get(0);
    }

    @PostMapping("/tool-runs/{runId}/approve")
    @Transactional
    public ToolRunView approve(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @PathVariable UUID runId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, APPROVER_ROLES, "Only owners and administrators can approve KOVI operations");
        List<PendingRun> pending = jdbc.query("""
                SELECT id, requested_by_membership_id, tool_key, arguments::text AS arguments
            FROM kovi_tool_runs WHERE tenant_id = ? AND id = ? AND status = 'PENDING_APPROVAL' FOR UPDATE""",
            (rs,row) -> new PendingRun(rs.getObject("id", UUID.class), rs.getObject("requested_by_membership_id", UUID.class),
                rs.getString("tool_key"), rs.getString("arguments")), tenant.tenantId(), runId);
        if (pending.isEmpty()) {
            List<ToolRunView> existing = findRun(tenant.tenantId(), runId);
            if (existing.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "KOVI operation was not found");
            if ("SUCCEEDED".equals(existing.get(0).status())) return existing.get(0);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "KOVI operation is not awaiting approval");
        }
        PendingRun run = pending.get(0);
        if (run.requestedBy().equals(tenant.membershipId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "A different workspace member must approve this operation");
        if (!"customer.create".equals(run.toolKey())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Unsupported KOVI tool operation");
        try {
            Map<?,?> args = mapper.readValue(run.arguments(), Map.class);
            String name = requiredString(args.get("fullName"));
            String email = optionalString(args.get("email")); String phone = optionalString(args.get("phone"));
            String notes = optionalString(args.get("notes")); UUID customerId = UUID.randomUUID();
            jdbc.update("INSERT INTO customers (id, tenant_id, full_name, email, phone, status, notes) VALUES (?, ?, ?, ?, ?, 'LEAD', ?)",
                customerId, tenant.tenantId(), name, email, phone, notes);
            jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, 'CUSTOMER_CREATED_BY_KOVI', 'CUSTOMER', ?, CAST(? AS jsonb))""",
                tenant.tenantId(), tenant.membershipId(), customerId, "{\"toolRunId\":\"" + runId + "\"}");
            jdbc.update("""
                UPDATE kovi_tool_runs SET status = 'SUCCEEDED', result = CAST(? AS jsonb),
                approved_by_membership_id = ?, approved_at = now(), completed_at = now(), updated_at = now()
                WHERE tenant_id = ? AND id = ? AND status = 'PENDING_APPROVAL'""",
                "{\"customerId\":\"" + customerId + "\",\"status\":\"LEAD\"}",
                tenant.membershipId(), tenant.tenantId(), runId);
            audit(tenant, "KOVI_TOOL_APPROVED_AND_EXECUTED", runId, run.toolKey());
            return findRun(tenant.tenantId(), runId).get(0);
        } catch (JsonProcessingException | IllegalArgumentException error) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Stored KOVI operation could not be processed");
        }
    }

    @PostMapping("/tool-runs/{runId}/reject")
    @Transactional
    public ToolRunView reject(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @PathVariable UUID runId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, APPROVER_ROLES, "Only owners and administrators can reject KOVI operations");
        List<PendingRun> pending = jdbc.query("""
                SELECT id, requested_by_membership_id, tool_key, arguments::text AS arguments
            FROM kovi_tool_runs WHERE tenant_id = ? AND id = ? AND status = 'PENDING_APPROVAL' FOR UPDATE""",
            (rs,row) -> new PendingRun(rs.getObject("id", UUID.class), rs.getObject("requested_by_membership_id", UUID.class),
                rs.getString("tool_key"), rs.getString("arguments")), tenant.tenantId(), runId);
        if (pending.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "KOVI operation is not awaiting approval");
        if (pending.get(0).requestedBy().equals(tenant.membershipId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "A different workspace member must reject this operation");
        jdbc.update("""
                UPDATE kovi_tool_runs SET status = 'REJECTED', approved_by_membership_id = ?, approved_at = now(),
            completed_at = now(), updated_at = now() WHERE tenant_id = ? AND id = ? AND status = 'PENDING_APPROVAL'""",
            tenant.membershipId(), tenant.tenantId(), runId);
        audit(tenant, "KOVI_TOOL_REJECTED", runId, pending.get(0).toolKey());
        return findRun(tenant.tenantId(), runId).get(0);
    }

    @GetMapping("/tool-runs")
    public List<ToolRunView> listRuns(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, REQUEST_ROLES, "An active workspace membership is required");
        String sql = """
            SELECT id, tool_key, status, requested_by_membership_id, approved_by_membership_id,
                   arguments::text AS arguments, result::text AS result, created_at, approved_at, completed_at
              FROM kovi_tool_runs WHERE tenant_id = ?
            """;
        if (APPROVER_ROLES.contains(tenant.role())) {
            return jdbc.query(sql + " ORDER BY created_at DESC, id DESC LIMIT 100", KoviToolController::mapRun, tenant.tenantId());
        }
        return jdbc.query(sql + " AND requested_by_membership_id = ? ORDER BY created_at DESC, id DESC LIMIT 100",
            KoviToolController::mapRun, tenant.tenantId(), tenant.membershipId());
    }

    private ToolRunView idempotentReplay(UUID tenantId, UUID requesterMembershipId, String hash, ToolRunView prior) {
        if (!requesterMembershipId.equals(prior.requestedByMembershipId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Idempotency key was already used by another workspace member");
        }
        String previousHash = jdbc.queryForObject("SELECT request_hash FROM kovi_tool_runs WHERE tenant_id = ? AND id = ?",
            String.class, tenantId, prior.id());
        if (!hash.equals(previousHash)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Idempotency key was already used for a different request");
        return prior;
    }
    private List<ToolRunView> findRun(UUID tenantId, UUID id) { return jdbc.query("""
                SELECT id, tool_key, status,
        requested_by_membership_id, approved_by_membership_id, arguments::text AS arguments, result::text AS result,
        created_at, approved_at, completed_at FROM kovi_tool_runs WHERE tenant_id = ? AND id = ?""",
        KoviToolController::mapRun, tenantId, id); }
    private List<ToolRunView> findRun(UUID tenantId, String key) { return jdbc.query("""
                SELECT id, tool_key, status,
        requested_by_membership_id, approved_by_membership_id, arguments::text AS arguments, result::text AS result,
        created_at, approved_at, completed_at FROM kovi_tool_runs WHERE tenant_id = ? AND idempotency_key = ?""",
        KoviToolController::mapRun, tenantId, key); }
    private static ToolRunView mapRun(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new ToolRunView(rs.getObject("id", UUID.class), rs.getString("tool_key"), rs.getString("status"),
            rs.getObject("requested_by_membership_id", UUID.class), rs.getObject("approved_by_membership_id", UUID.class),
            rs.getString("arguments"), rs.getString("result"), rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("approved_at", OffsetDateTime.class), rs.getObject("completed_at", OffsetDateTime.class));
    }
    private void audit(TenantMembership tenant, String action, UUID id, String key) {
        jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, 'KOVI_TOOL_RUN', ?, CAST(? AS jsonb))""", tenant.tenantId(), tenant.membershipId(), action, id,
            "{\"toolKey\":\"" + key + "\"}");
    }
    private String serialize(Object value) { try { return mapper.writeValueAsString(value); }
        catch (JsonProcessingException error) { throw badRequest("Invalid KOVI tool arguments"); } }
    private static String sha256(String value) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 unavailable", impossible); } }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String optionalString(Object value) { return value == null ? null : value.toString(); }
    private static String requiredString(Object value) { if (value == null || value.toString().isBlank()) throw new IllegalArgumentException("fullName required"); return value.toString(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static void requireRole(TenantMembership tenant, Set<String> roles, String message) {
        if (!roles.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
    public record ToolDefinition(String key, String name, String risk, String effect, String description, List<String> arguments) {}
    public record CreateCustomerToolRequest(@NotBlank @Size(max = 120) String idempotencyKey, @NotNull @Valid CreateCustomerArguments arguments) {}
    public record CreateCustomerArguments(@NotBlank @Size(max = 180) String fullName, @Email @Size(max = 320) String email,
        @Size(max = 40) String phone, @Size(max = 2000) String notes) {}
    public record ToolRunView(UUID id, String toolKey, String status, UUID requestedByMembershipId, UUID approvedByMembershipId,
        String arguments, String result, OffsetDateTime createdAt, OffsetDateTime approvedAt, OffsetDateTime completedAt) {}
    record PendingRun(UUID id, UUID requestedBy, String toolKey, String arguments) {}
}
