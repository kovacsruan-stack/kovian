package com.kovian.api.billing;

import com.kovian.api.tenant.TenantScoped;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Tenant-owned payment provider preferences for collecting money from the tenant's customers.
 * This is deliberately separate from StripeBillingController, which bills the tenant for KOVIAN.
 * Online provider selection never marks an account connected or enables charges; only manual offline recording is enabled directly.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/payment-settings")
@TenantScoped
public class TenantPaymentSettingsController {
    private static final List<String> PROVIDERS = List.of("NONE", "STRIPE_CONNECT", "MERCADO_PAGO", "ASAAS", "PAGARME", "MANUAL");
    private static final List<String> CURRENCIES = List.of("BRL", "EUR", "USD", "CAD");
    private final TenantAccessService tenantAccess;
    private final JdbcTemplate jdbc;

    public TenantPaymentSettingsController(TenantAccessService tenantAccess, JdbcTemplate jdbc) {
        this.tenantAccess = tenantAccess;
        this.jdbc = jdbc;
    }

    @GetMapping
    public PaymentSettings get(@PathVariable String tenantSlug) {
        TenantMembership membership = membership(tenantSlug);
        return jdbc.query("""
            SELECT provider_code,country_code,currency,connection_status,provider_account_id,
                   charges_enabled,recurring_enabled,pix_enabled,boleto_enabled,updated_at
              FROM tenant_payment_settings WHERE tenant_id = ?
            """, rs -> rs.next()
                ? new PaymentSettings(rs.getString("provider_code"), rs.getString("country_code"),
                    rs.getString("currency"), rs.getString("connection_status"),
                    rs.getString("provider_account_id"), rs.getBoolean("charges_enabled"),
                    rs.getBoolean("recurring_enabled"), rs.getBoolean("pix_enabled"),
                    rs.getBoolean("boleto_enabled"), rs.getTimestamp("updated_at").toInstant().toString())
                : new PaymentSettings("NONE", "BR", "BRL", "NOT_CONNECTED", null, false, false, false, false, null),
            membership.tenantId());
    }

    @PutMapping
    public PaymentSettings update(@PathVariable String tenantSlug, @Valid @RequestBody UpdatePaymentSettings input) {
        TenantMembership membership = membership(tenantSlug);
        requireAdmin(membership);
        String provider = input.provider().toUpperCase(Locale.ROOT);
        String country = input.countryCode().toUpperCase(Locale.ROOT);
        String currency = input.currency().toUpperCase(Locale.ROOT);
        if (!PROVIDERS.contains(provider) || !CURRENCIES.contains(currency)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment provider, country or currency.");
        }
        // Brazil-first release policy. Other regions can be enabled after provider availability/legal review.
        if (!country.equals("BR") && !List.of("PT", "US", "CA").contains(country)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This country is not enabled for payment configuration yet.");
        }
        String expectedCurrency = switch (country) {
            case "BR" -> "BRL";
            case "PT" -> "EUR";
            case "US" -> "USD";
            case "CA" -> "CAD";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported country.");
        };
        if (!currency.equals(expectedCurrency)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Currency must match the workspace country: " + expectedCurrency + ".");
        }
        if (provider.equals("MERCADO_PAGO") && !List.of("BR", "PT").contains(country)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mercado Pago is not enabled for the selected country in this release.");
        }
        if (provider.equals("ASAAS") && !country.equals("BR")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Asaas is available only for Brazilian workspaces in this release.");
        }
        if (provider.equals("PAGARME") && !country.equals("BR")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagar.me is available only for Brazilian workspaces in this release.");
        }
        // Manual mode enables only staff-recorded offline charges. Online providers remain
        // disabled until their own verified onboarding and webhook flows are implemented.
        String status = provider.equals("NONE") ? "NOT_CONNECTED"
            : provider.equals("MANUAL") ? "CONNECTED" : "PENDING_ONBOARDING";
        boolean manualChargesEnabled = provider.equals("MANUAL");
        jdbc.update("""
            INSERT INTO tenant_payment_settings
                (tenant_id,provider_code,country_code,currency,connection_status,provider_account_id,
                 charges_enabled,recurring_enabled,pix_enabled,boleto_enabled,updated_at)
            VALUES (?,?,?,?,?,NULL,?,FALSE,FALSE,FALSE,now())
            ON CONFLICT (tenant_id) DO UPDATE SET
                provider_code=EXCLUDED.provider_code,country_code=EXCLUDED.country_code,currency=EXCLUDED.currency,
                connection_status=EXCLUDED.connection_status,provider_account_id=NULL,
                charges_enabled=EXCLUDED.charges_enabled,recurring_enabled=FALSE,
                pix_enabled=FALSE,boleto_enabled=FALSE,updated_at=now()
            """, membership.tenantId(), provider, country, currency, status, manualChargesEnabled);
        return get(tenantSlug);
    }

    private TenantMembership membership(String slug) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwt)) throw new AccessDeniedException("Validated bearer identity is required.");
        return tenantAccess.resolveActiveMembership(jwt, slug);
    }

    private static void requireAdmin(TenantMembership membership) {
        if (!List.of("OWNER", "ADMIN").contains(membership.role())) {
            throw new AccessDeniedException("Only workspace owners or admins can configure payment providers.");
        }
    }

    public record UpdatePaymentSettings(
        @NotBlank @Pattern(regexp = "(?i)NONE|STRIPE_CONNECT|MERCADO_PAGO|ASAAS|PAGARME|MANUAL") String provider,
        @NotBlank @Pattern(regexp = "(?i)BR|PT|US|CA") String countryCode,
        @NotBlank @Pattern(regexp = "(?i)BRL|EUR|USD|CAD") String currency
    ) {}

    public record PaymentSettings(String provider, String countryCode, String currency,
        String connectionStatus, String providerAccountId, boolean chargesEnabled,
        boolean recurringEnabled, boolean pixEnabled, boolean boletoEnabled, String updatedAt) {}
}
