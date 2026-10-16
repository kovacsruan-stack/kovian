package com.kovian.api.billing;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Restricts outbound billing calls and browser return destinations to explicit trusted origins. */
public final class BillingUrlPolicy {
    private final Set<String> allowedOrigins;

    public BillingUrlPolicy(String configuredOrigins) {
        if (configuredOrigins == null || configuredOrigins.isBlank()) {
            throw new IllegalArgumentException("At least one billing return origin must be configured.");
        }
        this.allowedOrigins = Arrays.stream(configuredOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .map(BillingUrlPolicy::trustedOrigin)
            .collect(Collectors.toUnmodifiableSet());
        if (this.allowedOrigins.isEmpty()) {
            throw new IllegalArgumentException("At least one billing return origin must be configured.");
        }
    }

    public String validateReturnUrl(String value) {
        URI uri = absoluteHttps(value);
        if (!allowedOrigins.contains(origin(uri))
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || uri.getRawQuery() != null) {
            throw new IllegalArgumentException("Billing return URLs must use an approved origin and contain no query string.");
        }
        String path = uri.getRawPath();
        if (path != null && path.startsWith("//")) {
            throw new IllegalArgumentException("Billing return URL path is invalid.");
        }
        // Reject ambiguous separators and control characters before the URL reaches a browser or provider.
        if (value == null || value.indexOf('\\') >= 0 || value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Billing return URL contains invalid characters.");
        }
        return uri.toASCIIString();
    }

    public static URI validateStripeApiBaseUrl(String value) {
        URI uri = absoluteHttps(value);
        if (!"api.stripe.com".equalsIgnoreCase(uri.getHost())
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))
                || uri.getRawQuery() != null) {
            throw new IllegalArgumentException("Stripe API base URL must target https://api.stripe.com.");
        }
        return URI.create("https://api.stripe.com");
    }

    private static String trustedOrigin(String value) {
        URI uri = absoluteHttps(value);
        if ((uri.getPort() != -1 && uri.getPort() != 443)
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))
                || uri.getRawQuery() != null) {
            throw new IllegalArgumentException("Allowed billing origins must contain only an HTTPS origin.");
        }
        return origin(uri);
    }

    private static URI absoluteHttps(String value) {
        try {
            URI uri = URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                    || uri.getHost().isBlank()) {
                throw new IllegalArgumentException();
            }
            return uri;
        } catch (RuntimeException invalid) {
            throw new IllegalArgumentException("Billing URLs must be absolute HTTPS URLs without credentials or fragments.");
        }
    }

    private static String origin(URI uri) {
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return "https://" + host;
    }
}
