package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.booking.BookingController;
import com.kovian.api.customer.CustomerController;
import com.kovian.api.finance.EnterpriseFinanceController;
import com.kovian.api.finance.FinanceDocumentController;
import com.kovian.api.kovi.GeminiService;
import com.kovian.api.kovi.KoviAiAssistantController;
import com.kovian.api.kovi.KoviToolController;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

/**
 * Comprehensive negative multi-tenant isolation unit and integration tests across
 * core business verticals:
 * 1. Customers: cross-tenant access rejection
 * 2. Bookings: cross-tenant access rejection
 * 3. Financial accounts & documents: cross-tenant access rejection
 * 4. Team members & invitations: cross-tenant access rejection
 * 5. KOVI AI Assistant & Tools: cross-tenant access rejection
 */
class TenantIsolationSecurityIntegrationTest {

    private JdbcTemplate jdbc;
    private TenantAccessService tenantAccess;
    private ObjectMapper objectMapper;

    private static final String ISSUER = "https://auth.kovian.test/realms/kovian";
    private static final String TENANT_A_SLUG = "alpha-clinic";
    private static final String TENANT_B_SLUG = "beta-clinic";

    private static final UUID TENANT_A_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID TENANT_B_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private static final UUID USER_A_MEMBERSHIP_ID = UUID.fromString("11111111-0000-0000-0000-000000000001");
    private static final String USER_A_SUB = "user-alpha-sub";

    private JwtAuthenticationToken tokenUserA;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jdbc = mock(JdbcTemplate.class);
        tenantAccess = new TenantAccessService(jdbc);
        objectMapper = new ObjectMapper();

        Jwt jwt = Jwt.withTokenValue("jwt-token-alpha")
            .header("alg", "RS256")
            .issuer(ISSUER)
            .subject(USER_A_SUB)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .build();
        tokenUserA = new JwtAuthenticationToken(jwt, List.of(), USER_A_SUB);
        SecurityContextHolder.getContext().setAuthentication(tokenUserA);

        // User A only has membership in Tenant A ("alpha-clinic")
        TenantAccessService.TenantMembership membershipA = new TenantAccessService.TenantMembership(
            TENANT_A_ID, TENANT_A_SLUG, "OWNER", USER_A_MEMBERSHIP_ID
        );

        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_A_SUB), eq(TENANT_A_SLUG)))
            .thenReturn(List.of(membershipA));

        // When User A queries for Tenant B ("beta-clinic"), query returns empty list
        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_A_SUB), eq(TENANT_B_SLUG)))
            .thenReturn(List.of());
    }

    @Test
    void customerAccessAcrossTenantsIsStrictlyRejected() {
        CustomerController controller = new CustomerController(jdbc, tenantAccess);

        // Attempting to list customers in Tenant B using Tenant A credentials throws AccessDeniedException
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
            controller.list(TENANT_B_SLUG, null, null, 100, 0)
        );
        assertEquals("No active membership exists for the selected tenant.", ex.getMessage());

        // Attempting to create customer in Tenant B throws AccessDeniedException
        CustomerController.CustomerRequest createReq = new CustomerController.CustomerRequest(
            "Target Customer", "target@email.com", "11999998888", "Notes"
        );
        assertThrows(AccessDeniedException.class, () ->
            controller.create(TENANT_B_SLUG, createReq)
        );
    }

    @Test
    void bookingAccessAcrossTenantsIsStrictlyRejected() {
        BookingController controller = new BookingController(jdbc, tenantAccess);

        // Listing bookings of Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            controller.list(tokenUserA, TENANT_B_SLUG)
        );

        // Filtered listing of Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            controller.listFiltered(tokenUserA, TENANT_B_SLUG, null, null, null, null, 100, 0)
        );
    }

    @Test
    void financialLedgerAndDocumentsAcrossTenantsAreStrictlyIsolated() {
        EnterpriseFinanceController financeController = new EnterpriseFinanceController(jdbc, tenantAccess);
        FinanceDocumentController docController = new FinanceDocumentController(jdbc, tenantAccess, financeController);

        // Querying accounts of Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            financeController.listAccounts(tokenUserA, TENANT_B_SLUG, false)
        );

        // Querying documents of Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            docController.list(tokenUserA, TENANT_B_SLUG, 100, null)
        );
    }

    @Test
    void teamMembersAndInvitationsAcrossTenantsAreStrictlyIsolated() {
        TenantTeamController teamController = new TenantTeamController(jdbc, tenantAccess);
        TenantTeamInvitationController invitationController = new TenantTeamInvitationController(jdbc, tenantAccess);

        // Listing team members of Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            teamController.list(tokenUserA, TENANT_B_SLUG)
        );

        // Creating team invitation in Tenant B throws AccessDeniedException
        TenantTeamInvitationController.CreateInvitationRequest inviteReq =
            new TenantTeamInvitationController.CreateInvitationRequest("invited@example.com", "STAFF");
        assertThrows(AccessDeniedException.class, () ->
            invitationController.create(tokenUserA, TENANT_B_SLUG, inviteReq)
        );
    }

    @Test
    void koviAiAssistantAndToolsAcrossTenantsAreStrictlyIsolated() {
        GeminiService geminiMock = mock(GeminiService.class);
        KoviAiAssistantController aiController = new KoviAiAssistantController(geminiMock, tenantAccess, jdbc);
        KoviToolController toolsController = new KoviToolController(jdbc, tenantAccess, objectMapper);

        // Querying KOVI assistant in Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            aiController.status(tokenUserA, TENANT_B_SLUG)
        );
        verifyNoInteractions(geminiMock);

        // Submitting extraction prompt in Tenant B throws AccessDeniedException
        var extractReq = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre um cliente");
        assertThrows(AccessDeniedException.class, () ->
            aiController.extractCustomer(tokenUserA, TENANT_B_SLUG, extractReq)
        );
        verifyNoInteractions(geminiMock);

        // Querying available tools in Tenant B throws AccessDeniedException
        assertThrows(AccessDeniedException.class, () ->
            toolsController.tools(tokenUserA, TENANT_B_SLUG)
        );
    }

    @Test
    void entityLookupWithMismatchedTenantIdReturnsNotFound() {
        // Even within Tenant A, if a user queries or attempts to update a customer ID that belongs to Tenant B,
        // the SQL query includes 'WHERE tenant_id = ? AND id = ?', returning 0 rows and resulting in 404 NOT FOUND.
        UUID customerIdFromTenantB = UUID.randomUUID();

        CustomerController controller = new CustomerController(jdbc, tenantAccess);

        // Mock JDBC query: 0 rows found when filtered by TENANT_A_ID
        when(jdbc.query(contains("FROM customers WHERE tenant_id = ? AND id = ?"), any(RowMapper.class), eq(TENANT_A_ID), eq(customerIdFromTenantB)))
            .thenReturn(List.of());

        CustomerController.CustomerUpdateRequest updateReq = new CustomerController.CustomerUpdateRequest(
            "Name", "test@email.com", "11988887777", "ACTIVE", "Notes"
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            controller.update(TENANT_A_SLUG, customerIdFromTenantB, updateReq)
        );
        assertEquals(404, ex.getStatusCode().value());
    }
}
