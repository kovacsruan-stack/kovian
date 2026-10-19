package com.kovian.api.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class BillingUrlPolicyTest {
    @Test
    void rejectsMissingOrUnsafeConfiguredOrigins() {
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy(null));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("  "));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("https://kovian.app/path"));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("http://kovian.app"));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("https://user@kovian.app"));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("https://kovian.app?next=evil.example"));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("https://kovian.app,"));
        assertThrows(IllegalArgumentException.class, () -> new BillingUrlPolicy("https://kovian.app, ,https://staging.kovian.app"));
    }

    @Test
    void acceptsOnlyConfiguredReturnOriginsAndCleanPaths() {
        BillingUrlPolicy policy = new BillingUrlPolicy("https://kovian.app, https://staging.kovian.app");
        assertEquals("https://kovian.app/billing/success",
            policy.validateReturnUrl("https://kovian.app/billing/success"));
        assertEquals("https://kovian.app:443/billing/success",
            policy.validateReturnUrl("https://kovian.app:443/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app//evil.example/path"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://evil.example/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app/billing/success?next=https://evil.example"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://user@kovian.app/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app.evil.example/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app:8443/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app:444/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app\\@evil.example/billing/success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl("https://kovian.app/billing/\u0007success"));
        assertThrows(IllegalArgumentException.class,
            () -> policy.validateReturnUrl(null));
    }

    @Test
    void locksStripeApiBaseToTheOfficialOrigin() {
        assertEquals(java.net.URI.create("https://api.stripe.com"),
            BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://evil.example"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com.evil.example"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("http://api.stripe.com"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com/private"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com:444"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://user@api.stripe.com"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com?target=evil.example"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl("https://api.stripe.com#fragment"));
        assertThrows(IllegalArgumentException.class,
            () -> BillingUrlPolicy.validateStripeApiBaseUrl(null));
    }
}
